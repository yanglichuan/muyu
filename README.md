# 夜殿木鱼

一款装在手机里的木鱼。敲击、功课、功德和愿望都留在本机，不联网。

<p>
  <img src="screenshots/altar.png" width="220" alt="道场">
  <img src="screenshots/practice.png" width="220" alt="功课">
  <img src="screenshots/vault.png" width="220" alt="宝库">
  <img src="screenshots/book.png" width="220" alt="册子">
</p>

## 能做什么

- **道场**：点下去就响。连击要在 0.7 秒里接上，越稳加成越高，偶尔会出善哉。每满 108 下，额外结一笔百八。
- **功课**：慢板、中板、急板三档。先听三声，再敲十六声。正好、还行、错过都算数，十六声全中另有圆满。中途离开，这一轮不算。
- **宝库**：用结余请木鱼、殿堂、声音和助手。请回来就换上。助手自己敲，不抢你的连击。
- **册子**：每日一炷香、十四日账、愿望和成就。许愿 88，还愿退回 18。合上账本会清空，会先问一句。

静音、震动和星点都在册子里。账本存在应用自己的存储里。

## 编译

需要 Android SDK 35、JDK 17。

```bash
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

包名是 `com.muyu.app`。调试包会装成 `com.muyu.app.debug`，最低系统是 Android 8.0。

## 许可

[MIT](LICENSE)
