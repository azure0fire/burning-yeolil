# 열일 熱一

지금 할 일 하나만 크게 보여 주는 안드로이드 할 일 앱입니다. 뭘 하려고 했는지 자꾸 까먹는 사람을 위해 만들었습니다. 카테고리도 날짜도 없습니다.

<p><img src="docs/shot-1.webp" width="240" alt="지금 이거: 빨래 널기"> <img src="docs/shot-2.webp" width="240" alt="빨래 널기를 끝내고 약 먹기로 넘어간 화면"> <img src="docs/shot-3.webp" width="240" alt="할 일을 다 태운 화면"></p>

**받기: https://azure0fire.com/apps/yeolil/** (안드로이드 12 이상)

- 할 일이 쌓일수록 불꽃이 커지고, 다 끝내면 불씨만 남습니다.
- 「끝! 불 끄기」를 누르면 다음 할 일이 올라옵니다. 되돌릴 수 있습니다.
- 지금 할 일을 알림창과 홈 화면 위젯에도 띄웁니다.
- 다른 앱에서 글을 공유하면 할 일로 들어갑니다.
- 앱에 인터넷 권한이 없고, 적은 내용은 폰 안에 저장됩니다.

## 빌드

JDK 17과 Android SDK 35가 필요합니다. `local.properties`에 `sdk.dir`을 적고 실행합니다.

```
./gradlew assembleDebug
```

만든 사람: 청화
