#!/system/bin/sh
rm -f /data/local/tmp/q2.sh /data/local/tmp/q.sh /data/local/tmp/cleanup.sh /data/local/tmp/cleanup2.sh
echo '--- remaining test rows in MediaStore ---'
content query --uri content://media/external/images/media --projection _id:_display_name --where "_display_name LIKE 'DSH_%' OR _display_name LIKE 'dsh_%' OR _display_name LIKE 'dsh%'"
echo '--- album ---'
ls /sdcard/Pictures/PixelWatermarker/ 2>/dev/null
echo '--- tmp ---'
ls /data/local/tmp/ 2>/dev/null
