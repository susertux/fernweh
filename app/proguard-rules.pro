# Project specific ProGuard rules.

# AppWidgetProvider und Datenmodell explizit halten (Manifest deckt den
# Provider zwar ab, aber schadet nicht):
-keep class dev.susertux.fernweh.CountdownWidgetProvider { *; }
-keep class dev.susertux.fernweh.Trip { *; }
