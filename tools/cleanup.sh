#!/system/bin/sh
# Remove the files this test session pushed into the gallery.
rm -f /sdcard/DCIM/Camera/DSH_TEST_0001.jpg
rm -f /sdcard/Pictures/dsh_pixel_test.jpg
rm -f /sdcard/Pictures/dsh_gps.jpg
rm -f /sdcard/Pictures/dsh_pixel_test*2.jpg
content delete --uri content://media/external/images/media --where "_display_name LIKE 'DSH_%'"
content delete --uri content://media/external/images/media --where "_display_name LIKE 'dsh_%'"
content query --uri content://media/external/images/media --projection _id:_display_name --where "_display_name LIKE 'dsh%'"
