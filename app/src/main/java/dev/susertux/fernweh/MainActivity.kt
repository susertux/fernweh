// SPDX-License-Identifier: Apache-2.0
package dev.susertux.fernweh

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Reise-Übersicht: Liste aller Reisen plus aufklappbares Formular zum
 * Anlegen/Bearbeiten (Name, Abflugdatum/-uhrzeit, eigenes Hintergrundbild
 * pro Reise). Das Widget zeigt automatisch die nächste anstehende Reise.
 */
class MainActivity : ComponentActivity() {

    private lateinit var btnNewTrip: Button
    private lateinit var formContainer: LinearLayout
    private lateinit var inputName: EditText
    private lateinit var textDateTime: TextView
    private lateinit var textReturn: TextView
    private lateinit var previewImage: ImageView
    private lateinit var textStatus: TextView
    private lateinit var btnSave: Button
    private lateinit var listContainer: LinearLayout
    private lateinit var tripsEmpty: TextView

    private var departureMillis: Long = 0L
    private var returnMillis: Long = 0L
    private var editingTripId: Long? = null
    private var pendingImageTripId: Long? = null
    private var selectedCountryCode: String = ""
    private var countryTextDirty = false
    private var suppressCountryTextChange = false

    private lateinit var spinnerNotify: Spinner
    private val notifyDaysValues by lazy {
        resources.getIntArray(R.array.notify_days_values)
    }
    private lateinit var spinnerCountry: AutoCompleteTextView
    private val countryCodes by lazy {
        resources.getStringArray(R.array.country_codes)
    }
    private val countryNames by lazy {
        resources.getStringArray(R.array.country_names)
    }

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val dateTimeFormat = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.GERMANY)

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            // ID beim Öffnen des Pickers capturen, nicht beim Rückgabewert lesen
            val id = pendingImageTripId
            pendingImageTripId = null
            if (uri != null && id != null) {
                saveBackgroundImage(uri, id)
            }
        }

    private val pickImport =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) importTrips(uri)
        }

    private var lastDeletedTrip: Trip? = null
    private var lastDeletedImageBackup: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // targetSdk 35+ erzwingt edge-to-edge: Content hinter System bars zeichnen,
        // aber per Insets wieder einrücken.
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        TripStorage.cleanupTemporaryBackgrounds(this)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        btnNewTrip = findViewById(R.id.btn_new_trip)
        formContainer = findViewById(R.id.form_container)
        inputName = findViewById(R.id.input_name)
        textDateTime = findViewById(R.id.text_datetime)
        textReturn = findViewById(R.id.text_return)
        previewImage = findViewById(R.id.preview_image)
        textStatus = findViewById(R.id.text_status)
        btnSave = findViewById(R.id.btn_save)
        listContainer = findViewById(R.id.list_container)
        tripsEmpty = findViewById(R.id.trips_empty)
        spinnerNotify = findViewById(R.id.spinner_notify)
        spinnerCountry = findViewById(R.id.spinner_country)
        spinnerCountry.isSaveEnabled = false
        spinnerCountry.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, countryNames)
        )
        spinnerCountry.setOnItemClickListener { _, _, position, _ ->
            // Position bezieht sich auf die gefilterte Liste -> Code über den Text lösen
            val name = spinnerCountry.text.toString()
            val idx = countryNames.indexOf(name)
            selectedCountryCode = if (idx >= 0) countryCodes[idx] else ""
            countryTextDirty = true
        }
        spinnerCountry.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus && !countryTextDirty) {
                setCountryText(countryNameFor(selectedCountryCode), clean = false)
            }
        }
        spinnerCountry.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (!suppressCountryTextChange) countryTextDirty = true
            }
        })

        spinnerNotify.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            resources.getStringArray(R.array.notify_options)
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        val btnPickDateTime: Button = findViewById(R.id.btn_pick_datetime)
        val btnPickReturn: Button = findViewById(R.id.btn_pick_return)
        val btnPickImage: Button = findViewById(R.id.btn_pick_image)
        val btnCancel: Button = findViewById(R.id.btn_cancel)

        restoreFormState(savedInstanceState)
        updateDateTimeText()
        updateReturnText()
        renderTripList()

        btnNewTrip.setOnClickListener { startNewTrip() }
        btnPickDateTime.setOnClickListener { showDatePicker() }
        btnPickReturn.setOnClickListener { showReturnPicker() }
        btnPickImage.setOnClickListener {
            pendingImageTripId = editingTripId
            pickImage.launch("image/*")
        }
        btnSave.setOnClickListener { saveTrip() }
        btnCancel.setOnClickListener { hideForm() }
        findViewById<Button>(R.id.btn_export).setOnClickListener { exportTrips() }
        findViewById<Button>(R.id.btn_import).setOnClickListener { pickImport.launch("*/*") }
        // „Rückgängig“ nach dem Löschen einer Reise.
        textStatus.setOnClickListener {
            val trip = lastDeletedTrip
            if (trip != null) {
                val backup = lastDeletedImageBackup
                lastDeletedTrip = null
                lastDeletedImageBackup = null
                val restored = TripStorage.restoreBackground(this, trip.id, backup)
                TripStorage.addOrUpdateTrip(this, if (restored) trip else trip.copy(hasImage = false))
                afterChange(
                    if (restored) getString(R.string.saved)
                    else getString(R.string.image_error, getString(R.string.image_move_failed))
                )
            }
        }

        requestNotificationPermissionIfNeeded()
        handlePendingTrip()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePendingTrip()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong(STATE_DEPARTURE, departureMillis)
        outState.putLong(STATE_RETURN, returnMillis)
        outState.putLong(STATE_EDITING_ID, editingTripId ?: 0L)
        outState.putLong(STATE_PENDING_IMAGE_ID, pendingImageTripId ?: 0L)
        outState.putString(STATE_COUNTRY_CODE, selectedCountryCode)
        outState.putString(STATE_COUNTRY_TEXT, spinnerCountry.text.toString())
        outState.putBoolean(STATE_COUNTRY_DIRTY, countryTextDirty)
        outState.putString(STATE_NAME, inputName.text.toString())
        outState.putString(STATE_SAVE_TEXT, btnSave.text.toString())
        outState.putInt(STATE_NOTIFY_DAYS, selectedNotifyDays())
        outState.putBoolean(STATE_FORM_VISIBLE, formContainer.isVisible)
        super.onSaveInstanceState(outState)
    }

    private fun restoreFormState(state: Bundle?) {
        if (state == null) return
        departureMillis = state.getLong(STATE_DEPARTURE)
        returnMillis = state.getLong(STATE_RETURN)
        editingTripId = state.getLong(STATE_EDITING_ID).takeIf { it != 0L }
        pendingImageTripId = state.getLong(STATE_PENDING_IMAGE_ID).takeIf { it != 0L }
        selectedCountryCode = state.getString(STATE_COUNTRY_CODE).orEmpty()
        inputName.setText(state.getString(STATE_NAME).orEmpty())
        setCountryText(
            state.getString(STATE_COUNTRY_TEXT) ?: countryNameFor(selectedCountryCode),
            clean = true
        )
        countryTextDirty = state.getBoolean(STATE_COUNTRY_DIRTY, false)
        setNotifySelection(state.getInt(STATE_NOTIFY_DAYS, Trip.NOTIFY_OFF))
        btnSave.text = state.getString(STATE_SAVE_TEXT) ?: getString(R.string.btn_save)

        val formVisible = state.getBoolean(STATE_FORM_VISIBLE)
        formContainer.visibility = if (formVisible) View.VISIBLE else View.GONE
        btnNewTrip.visibility = if (formVisible) View.GONE else View.VISIBLE
        if (formVisible) loadPreview() else previewImage.visibility = View.GONE
    }

    /** Öffnet nur eine zuvor vom internen Dispatcher validierte Reise. */
    private fun handlePendingTrip() {
        val id = TripOpenActivity.consumePendingTripId(this)
        if (id != 0L) {
            TripStorage.getTrips(this).find { it.id == id }?.let { startEdit(it) }
        }
    }

    private fun importTrips(uri: Uri) {
        textStatus.text = getString(R.string.import_running)
        Thread {
            try {
                val json = readImportJson(uri)
                val trips = TripImport.parse(json).map { trip ->
                    trip.copy(
                        hasImage = trip.hasImage && TripStorage.backgroundFile(this, trip.id).exists()
                    )
                }
                runOnUiThread { confirmImport(trips) }
            } catch (e: Exception) {
                runOnUiThread {
                    textStatus.text = getString(R.string.import_error, e.message ?: "?")
                }
            }
        }.start()
    }

    private fun readImportJson(uri: Uri): String {
        contentResolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0L
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > MAX_IMPORT_BYTES) {
                    throw IllegalArgumentException(getString(R.string.import_too_large, MAX_IMPORT_BYTES))
                }
                output.write(buffer, 0, count)
            }
            return output.toByteArray().toString(Charsets.UTF_8)
        } ?: throw IllegalArgumentException("Datei nicht lesbar")
    }

    private fun confirmImport(trips: List<Trip>) {
        textStatus.text = ""
        AlertDialog.Builder(this)
            .setTitle(R.string.import_confirm_title)
            .setMessage(
                getString(
                    R.string.import_confirm_message,
                    trips.size,
                    TripStorage.getTrips(this).size
                )
            )
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.import_confirm_replace) { _, _ ->
                TripStorage.saveTrips(this, trips)
                afterChange(getString(R.string.import_ok, trips.size))
            }
            .show()
    }

    /** Exportiert die Reiseliste als JSON-Datei direkt nach Download/. */
    private fun exportTrips() {
        val json = TripStorage.toJson(TripStorage.getTrips(this))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val name = "fernweh-reisen-${
                    SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(java.util.Date())
                }.json"
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Downloads.DISPLAY_NAME, name)
                    put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(
                        android.provider.MediaStore.Downloads.RELATIVE_PATH,
                        android.os.Environment.DIRECTORY_DOWNLOADS
                    )
                    put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = contentResolver.insert(
                    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                ) ?: throw IllegalStateException("insert failed")
                contentResolver.openOutputStream(uri).use { out ->
                    out?.write(json.toByteArray(Charsets.UTF_8))
                        ?: throw IllegalStateException("no stream")
                }
                values.clear()
                values.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
                contentResolver.update(uri, values, null, null)
                afterChange(getString(R.string.export_saved, "Download/$name"))
            } catch (e: Exception) {
                afterChange(getString(R.string.export_failed, e.message ?: "?"))
            }
        } else {
            // Android < 10: kein MediaStore.Downloads — Fallback Teilen-Dialog.
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                putExtra(Intent.EXTRA_TEXT, json)
            }
            startActivity(Intent.createChooser(send, getString(R.string.export_chooser_title)))
        }
    }

    companion object {
        /** Interner Extra-Schlüssel für TripOpenActivity und Widget-Intents. */
        const val EXTRA_TRIP_ID = "dev.susertux.fernweh.EXTRA_TRIP_ID"
        private const val STATE_DEPARTURE = "fernweh.departureMillis"
        private const val STATE_RETURN = "fernweh.returnMillis"
        private const val STATE_EDITING_ID = "fernweh.editingTripId"
        private const val STATE_PENDING_IMAGE_ID = "fernweh.pendingImageTripId"
        private const val STATE_COUNTRY_CODE = "fernweh.selectedCountryCode"
        private const val STATE_COUNTRY_TEXT = "fernweh.countryText"
        private const val STATE_COUNTRY_DIRTY = "fernweh.countryTextDirty"
        private const val STATE_NAME = "fernweh.tripName"
        private const val STATE_SAVE_TEXT = "fernweh.saveText"
        private const val STATE_NOTIFY_DAYS = "fernweh.notifyDaysBefore"
        private const val STATE_FORM_VISIBLE = "fernweh.formVisible"
        private const val MAX_IMPORT_BYTES = 1_000_000L
        private const val PREVIEW_IMAGE_MAX = 1024
        private const val THUMBNAIL_IMAGE_MAX = 96
    }

    /** POST_NOTIFICATIONS braucht ab Android 13 eine Laufzeit-Freigabe. */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun discardPendingImage() {
        editingTripId?.let { TripStorage.pendingBackgroundFile(this, it).delete() }
    }

    private fun startNewTrip() {
        discardPendingImage()
        editingTripId = System.currentTimeMillis()
        inputName.setText("")
        departureMillis = 0L
        returnMillis = 0L
        updateDateTimeText()
        updateReturnText()
        setNotifySelection(Trip.NOTIFY_OFF)
        selectedCountryCode = ""
        setCountryText(countryNames[0], clean = true)
        btnSave.text = getString(R.string.btn_save)
        showForm()
    }

    private fun startEdit(trip: Trip) {
        discardPendingImage()
        editingTripId = trip.id
        inputName.setText(trip.name)
        departureMillis = trip.departureMillis
        returnMillis = trip.returnMillis
        updateDateTimeText()
        updateReturnText()
        setNotifySelection(trip.notifyDaysBefore)
        selectedCountryCode = trip.countryCode
        setCountryText(countryNameFor(trip.countryCode), clean = true)
        btnSave.text = getString(R.string.btn_update)
        textStatus.text = ""
        showForm()
    }

    private fun setCountryText(text: String, clean: Boolean) {
        suppressCountryTextChange = true
        spinnerCountry.setText(text)
        suppressCountryTextChange = false
        if (clean) countryTextDirty = false
    }

    private fun setNotifySelection(daysBefore: Int) {
        val idx = notifyDaysValues.indexOf(daysBefore)
        spinnerNotify.setSelection(if (idx >= 0) idx else notifyDaysValues.indexOf(Trip.NOTIFY_OFF))
    }

    private fun selectedNotifyDays(): Int =
        notifyDaysValues.getOrElse(spinnerNotify.selectedItemPosition) { Trip.NOTIFY_OFF }

    private fun countryNameFor(code: String): String {
        val idx = countryCodes.indexOf(code)
        return if (idx >= 0) countryNames[idx] else countryNames[0]
    }

    private fun showForm() {
        formContainer.visibility = View.VISIBLE
        btnNewTrip.visibility = View.GONE
        loadPreview()
    }

    private fun hideForm() {
        formContainer.visibility = View.GONE
        btnNewTrip.visibility = View.VISIBLE
        discardPendingImage()
        editingTripId = null
        inputName.setText("")
        departureMillis = 0L
        returnMillis = 0L
        updateDateTimeText()
        updateReturnText()
        previewImage.visibility = View.GONE
    }

    private fun showDatePicker() {
        showDateTimePicker(
            initial = departureMillis,
            onPicked = { departureMillis = it; updateDateTimeText() }
        )
    }

    private fun showReturnPicker() {
        showDateTimePicker(
            initial = returnMillis,
            onPicked = { returnMillis = it; updateReturnText() }
        )
    }

    private fun showDateTimePicker(initial: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance()
        if (initial > 0L) cal.timeInMillis = initial
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val timeCal = Calendar.getInstance()
                if (initial > 0L) timeCal.timeInMillis = initial
                TimePickerDialog(
                    this,
                    { _, hour, minute ->
                        val result = Calendar.getInstance()
                        result.set(year, month, dayOfMonth, hour, minute, 0)
                        result.set(Calendar.MILLISECOND, 0)
                        onPicked(result.timeInMillis)
                    },
                    timeCal.get(Calendar.HOUR_OF_DAY),
                    timeCal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateDateTimeText() {
        textDateTime.text =
            if (departureMillis > 0L) dateTimeFormat.format(departureMillis)
            else getString(R.string.no_datetime)
    }

    private fun updateReturnText() {
        textReturn.text =
            if (returnMillis > 0L) dateTimeFormat.format(returnMillis)
            else getString(R.string.no_return)
    }

    private fun saveBackgroundImage(uri: Uri, tripId: Long) {
        textStatus.text = getString(R.string.image_saving)
        Thread {
            val temp = TripStorage.pendingBackgroundTempFile(this, tripId)
            try {
                temp.delete()
                val maxSize = 1280
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val sample = TripStorage.sampleSize(bounds.outWidth, bounds.outHeight, maxSize)
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                val bitmap = contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                } ?: throw IllegalStateException("decode failed")

                try {
                    temp.outputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    }
                } finally {
                    bitmap.recycle()
                }
                val pending = TripStorage.pendingBackgroundFile(this, tripId)
                if (!TripStorage.moveReplacing(temp, pending)) {
                    throw IllegalStateException("move failed")
                }
                runOnUiThread {
                    loadPreview()
                    textStatus.text = getString(R.string.image_saved)
                }
            } catch (e: Exception) {
                temp.delete()
                runOnUiThread {
                    textStatus.text = getString(R.string.image_error, e.message ?: "")
                }
            }
        }.start()
    }

    private fun loadPreview() {
        val id = editingTripId
        val file = id?.let { tripId ->
            TripStorage.pendingBackgroundFile(this, tripId).takeIf { it.exists() }
                ?: TripStorage.backgroundFile(this, tripId)
        }
        val bitmap = if (file != null && file.exists()) {
            TripStorage.decodeScaledFile(file, PREVIEW_IMAGE_MAX)
        } else {
            null
        }
        if (bitmap != null) {
            previewImage.setImageBitmap(bitmap)
            previewImage.visibility = View.VISIBLE
        } else {
            previewImage.visibility = View.GONE
        }
    }

    private fun saveTrip() {
        val id = editingTripId
        if (id == null) {
            textStatus.text = getString(R.string.error_no_form)
            return
        }
        if (departureMillis <= 0L) {
            textStatus.text = getString(R.string.error_no_datetime)
            return
        }
        if (returnMillis > 0L && returnMillis <= departureMillis) {
            textStatus.text = getString(R.string.error_return_before_departure)
            return
        }
        if (!TripStorage.commitPendingBackground(this, id)) {
            textStatus.text = getString(R.string.image_error, getString(R.string.image_move_failed))
            return
        }
        val name = inputName.text.toString().trim()
        // Eigenes Foto hat Vorrang (hasImage = Datei existiert); ohne Foto
        // greift beim Rendern die Länderflagge (assets/flags/<code>.png).
        val hasImage = TripStorage.backgroundFile(this, id).exists()
        // Ohne Textänderung bleibt der tracked Code erhalten (auch für entfernte Legacy-Codes);
        // manuelle Eingaben und Auswahlen werden auf die aktuelle Liste gemappt.
        val countryCode = if (!countryTextDirty) {
            selectedCountryCode
        } else {
            val countryIdx = countryNames.indexOf(spinnerCountry.text.toString())
            if (countryIdx >= 0) countryCodes[countryIdx] else ""
        }
        TripStorage.addOrUpdateTrip(
            this,
            Trip(
                id, name, departureMillis,
                hasImage = hasImage,
                returnMillis = returnMillis,
                notifyDaysBefore = selectedNotifyDays(),
                countryCode = countryCode
            )
        )
        afterChange(getString(R.string.saved))
        hideForm()
    }

    private fun afterChange(status: String) {
        WidgetScheduler.updateWidgetsAndSchedule(this)
        TripNotifications.reschedule(this)
        renderTripList()
        textStatus.text = status
    }

    private fun renderTripList() {
        val trips = TripStorage.getTrips(this).sortedBy { it.departureMillis }
        listContainer.removeAllViews()
        tripsEmpty.visibility = if (trips.isEmpty()) View.VISIBLE else View.GONE
        for (trip in trips) {
            val row = layoutInflater.inflate(R.layout.trip_list_item, listContainer, false)
            row.findViewById<TextView>(R.id.trip_name).text =
                trip.name.ifBlank { getString(R.string.default_trip) }
            row.findViewById<TextView>(R.id.trip_date).text = dateTimeFormat.format(trip.departureMillis)
            val thumb = row.findViewById<ImageView>(R.id.trip_thumb)
            val imageFile = TripStorage.backgroundFile(this, trip.id)
            val bitmap = if (trip.hasImage && imageFile.exists()) {
                TripStorage.decodeScaledFile(imageFile, THUMBNAIL_IMAGE_MAX)
            } else {
                null
            }
            if (bitmap != null) {
                thumb.setImageBitmap(bitmap)
                thumb.visibility = View.VISIBLE
            } else {
                thumb.visibility = View.GONE
            }
            row.setOnClickListener { startEdit(trip) }
            row.findViewById<Button>(R.id.trip_delete).setOnClickListener { deleteTrip(trip) }
            listContainer.addView(row)
        }
    }

    private fun deleteTrip(trip: Trip) {
        lastDeletedImageBackup?.delete()
        val backup = TripStorage.backupBackground(this, trip.id)
        TripStorage.deleteTrip(this, trip.id)
        if (editingTripId == trip.id) hideForm()
        lastDeletedTrip = trip
        lastDeletedImageBackup = backup
        afterChange(getString(R.string.trip_deleted))
        textStatus.text = getString(R.string.trip_deleted_undo)
    }
}
