# Project specific ProGuard rules.

# AppWidgetProvider und Datenmodell explizit halten (Manifest deckt den
# Provider zwar ab, aber schadet nicht):
-keep class com.example.reisecountdown.CountdownWidgetProvider { *; }
-keep class com.example.reisecountdown.Trip { *; }
