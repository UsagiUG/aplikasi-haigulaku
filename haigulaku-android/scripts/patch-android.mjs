// Jalankan setelah "cap add android": atur minSdk 26 (Android 8.0, NFR-04), izin kamera, dan matikan auto-backup.
import fs from 'node:fs';

const vg = 'android/variables.gradle';
fs.writeFileSync(vg, fs.readFileSync(vg, 'utf8').replace(/minSdkVersion\s*=\s*\d+/, 'minSdkVersion = 26'));

const mf = 'android/app/src/main/AndroidManifest.xml';
let m = fs.readFileSync(mf, 'utf8');
if (!m.includes('android.permission.CAMERA')) {
  m = m.replace('</manifest>', '    <uses-permission android:name="android.permission.CAMERA" />\n    <uses-feature android:name="android.hardware.camera" android:required="false" />\n</manifest>');
}
m = m.replace('android:allowBackup="true"', 'android:allowBackup="false"');
fs.writeFileSync(mf, m);
console.log('Android dipatch: minSdk 26, izin kamera, allowBackup=false');
