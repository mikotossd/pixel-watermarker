#!/system/bin/sh
# Remove files created by this verification session.
for name in PixelWatermark_20261128_232627.jpg PixelWatermark_20261128_232650.jpg PXL_20261128_223002.jpg PXL_20261128_223757.jpg DSH_SHARE_TEST.jpg; do
  rm -f "/sdcard/Pictures/PixelWatermarker/$name"
  rm -f "/sdcard/DCIM/Camera/$name"
done
content delete --uri content://media/external/images/media --where "_display_name LIKE 'PixelWatermark_%'"
content delete --uri content://media/external/images/media --where "_display_name LIKE 'DSH_%'"
content delete --uri content://media/external/images/media --where "_display_name LIKE 'PXL_2026112%'"
echo '--- remaining in album ---'
ls /sdcard/Pictures/PixelWatermarker/
