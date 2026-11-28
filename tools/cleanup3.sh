#!/system/bin/sh
# Remove only the files this verification session created (exact names).
for f in   /sdcard/DCIM/Camera/ZZ_PROBE_CAMERA.jpg   /sdcard/DCIM/PixelWatermarker/ZZ_PROBE_DCIMSUB.jpg   /sdcard/Pictures/ZZ_PROBE_PICTURES.jpg   /sdcard/Pictures/PixelWatermarker/ZZ_PROBE_ALBUM.jpg   /sdcard/DCIM/Camera/ZZ_SAVE_TEST.jpg   /sdcard/DCIM/Camera/PixelWatermark_20261128_233914.jpg   /sdcard/DCIM/PixelWatermarker/PixelWatermark_20261128_233754.jpg
do
  rm -f "$f"
done
content delete --uri content://media/external/images/media --where "_display_name LIKE 'ZZ_%'"
content delete --uri content://media/external/images/media --where "_display_name LIKE 'PixelWatermark_20261128_2339%'"
content delete --uri content://media/external/images/media --where "_display_name LIKE 'PixelWatermark_20261128_2337%'"
echo '--- DCIM/PixelWatermarker ---'
ls -l /sdcard/DCIM/PixelWatermarker/ 2>/dev/null
echo '--- Pictures/PixelWatermarker ---'
ls -l /sdcard/Pictures/PixelWatermarker/ 2>/dev/null
echo '--- ZZ leftovers ---'
find /sdcard -maxdepth 3 -name 'ZZ_*' 2>/dev/null
