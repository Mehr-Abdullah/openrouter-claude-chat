# Nexus Chat

ChatGPT/Claude-style **Android chat app** powered by **OpenRouter**.

## Features
- Claude models prioritized, then ChatGPT/OpenAI, then other strong models
- OpenRouter API key entered in-app (saved on phone only)
- Full chat history stored locally on the phone
- Dark ChatGPT-like UI

## Privacy / storage
- No API key in this repo
- APK is built in **GitHub Actions** (cloud), not on your PC
- After cloning briefly to push, delete the local folder to keep PC storage free

## Install APK
1. Open **Releases** on this GitHub repo
2. Download `app-release.apk` (or `app-release-unsigned.apk`)
3. Install on Android
4. Open **Settings** → paste your OpenRouter API key

## Develop (optional)
Web UI lives in `www/`. Android WebView wrapper is in `android/`.
