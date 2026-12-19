# TalkView 1.2

**TalkView is an unofficial Android viewer developed only for testing purposes.**
It was built to compare how [Two Strangers](https://twostrangers.bd/) displays saved friends in different browser sessions. It is independent of the site operator. No APK is distributed here.

## What the two buttons test

| Button | What opens | How to interpret the result |
| --- | --- | --- |
| Use Firefox session | A Custom Tab requested from Firefox for Android | Firefox manages site data. A visible friend may come from an existing session, so this alone cannot demonstrate successful recovery. |
| Use built-in viewer | Android System WebView with its own cookies and DOM storage | This provides a separate environment for testing the website’s recovery form. |

The [Android activity](Main.java) opens the public homepage. The tester uses the website’s own Friends interface. TalkView does not extract recovery codes, copy cookies between browsers, inject scripts, automate chats or maintain its own friend list. The **Reconnect friends** command recreates the WebView while keeping site data. It can interrupt an active chat.

## Manual comparison

1. Use a test friendship you control. Confirm the original browser still lists the friend after a refresh.
2. Follow the [website’s recovery instructions](https://twostrangers.bd/help) in a separate ordinary browser first. Record the friend count before and after restarting that browser.
3. Repeat in the built-in viewer. Compare the count with Firefox mode on the same phone.
4. Distinguish a missing contact from a missing local nickname. When the test contact is online, check whether a chat can be opened.

Keep names, messages, device identifiers and backup codes private. Testers must be 18 or older and follow the [site rules](https://twostrangers.bd/terms). The app lock and screenshot restrictions cover the built-in viewer. Firefox controls its own tab.

## Build a local test APK

Requires Android 11 or later to run. To build on Linux, use JDK 21, Android SDK Platform 36, Android SDK Build Tools 36.0.0, Bash, ZIP and OpenSSL. Set ANDROID_HOME to your SDK directory and run the following from the repository root.

```sh
bash build.sh
```

The script verifies the signature and alignment of `build/TalkView-test.apk`. It generates a local test key on first use. Keep the entire build directory private. A locally signed build cannot update an existing installation signed with another key. Use a separate test device or profile to preserve existing site data.
