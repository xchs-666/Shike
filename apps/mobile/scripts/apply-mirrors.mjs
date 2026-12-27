import fs from 'node:fs';
import path from 'node:path';

// Some networks cannot reach Google Maven directly. Put accessible mirrors
// before google()/mavenCentral() in Capacitor's generated Gradle files.
const root = path.resolve(import.meta.dirname, '..');
const files = [
  'android/build.gradle',
  'android/capacitor-cordova-android-plugins/build.gradle',
  'node_modules/@capacitor/android/capacitor/build.gradle',
];
const pattern = /repositories\s*\{\s*google\(\)\s*mavenCentral\(\)/g;
const replacement = [
  'repositories {',
  "        maven { url = uri('https://maven.aliyun.com/repository/google') }",
  "        maven { url = uri('https://maven.aliyun.com/repository/public') }",
  "        maven { url = uri('https://maven.aliyun.com/repository/gradle-plugin') }",
  '        google()',
  '        mavenCentral()',
].join('\n');

for (const relative of files) {
  const file = path.join(root, relative);
  if (!fs.existsSync(file)) {
    console.log(`[skip missing] ${relative}`);
    continue;
  }
  const before = fs.readFileSync(file, 'utf8');
  const after = before.replace(pattern, replacement);
  if (after === before) {
    console.log(`[skip] ${relative}`);
  } else {
    fs.writeFileSync(file, after);
    console.log(`[mirror] ${relative}`);
  }
}
