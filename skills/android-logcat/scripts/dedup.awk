# Collapse consecutive identical logcat lines into "[xN] <line>".
# Unique lines pass through unchanged.
#   adb logcat ... | awk -f dedup.awk
prev == $0 { count++; next }
count > 1  { print "[x" count "] " prev }
count == 1 { print prev }
{ prev = $0; count = 1 }
END {
  if (count > 1) print "[x" count "] " prev
  else if (count == 1) print prev
}
