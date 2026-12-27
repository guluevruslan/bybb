# Keep the original file name and line numbers in stack traces, so a crash
# report from the shrunk build can be mapped back to our source.
-keepattributes SourceFile,LineNumberTable

# Hide the original source file name in stack traces; mapping.txt holds the map.
-renamesourcefileattribute SourceFile
