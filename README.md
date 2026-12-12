## Android SDK for Katcha

###### [Installation](#installation) | [Example](#display-a-katcha-challenge) | [Configs](#config-params)

This SDK provides a wrapper for [Katcha](https://docs.katcha.eu). You will need to configure a `site key` and a `secret key` from your katcha account in order to use it.


### Installation

## Gradle
<pre>
// Register JitPack Repository inside the root build.gradle file
repositories {
    <b>maven { url 'https://jitpack.io' }</b> 
}
// Add Katcha sdk dependency inside the app's build.gradle file
dependencies {
    <b>implementation 'com.github.katcha:katcha_android_sdk:v0.1.1'</b>
}
</pre>

## Maven
```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

//Step 2. Add the dependency
<dependency>
    <groupId>com.github.katcha</groupId>
    <artifactId>katcha_android_sdk</artifactId>
    <version>v0.1.1</version>
</dependency>
```



#### Display a Katcha challenge

The following snippet code will ask the user to complete a challenge. 

```java

KatchaDialog.KatchaListener katchaListener = new KatchaDialog.KatchaListener() {
    @Override
    public void onSuccess(String token) {
        Toast.makeText(MainActivity.this, "Puzzle Solved, Token Generated!",
                Toast.LENGTH_LONG).show();
        katchaDialog.dismiss();

        Log.d("Token: [" + token + "]");
        txvLog.setText("KatchaToken: \n" + token);
    }

    @Override
    public void onCancel() {
        katchaDialog.dismiss();
    }
};

KatchaDialog.Builder katchaDialogBuilder = new KatchaDialog.Builder(
    YOUR_API_SITE_KEY, DOMAIN, katchaListener);
katchaDialog = katchaDialogBuilder.build();
katchaDialog.show(getSupportFragmentManager(), "katcha_dialog");
```
To set theme, bg_color or custom url you can instantiate dialog like this :

```java
KatchaDialog.Builder katchaDialogBuilder = new KatchaDialog.Builder(
    YOUR_API_SITE_KEY, DOMAIN, katchaListener);
katchaDialogBuilder.setTheme("dark"); //Optional
katchaDialogBuilder.setBackgroundColor("#7E7E7E"); //Optional
katchaDialogBuilder.setChallengeUrl(YOUR_URL); //Optional
katchaDialog = katchaDialogBuilder.build();
```

You can also set timeout and listener for response code:

```java
katchaDialogBuilder.setResponseCodeListener(new KatchaDialog.ResponseCodeListener() {
    @Override
    public void onResponse(int statusCode) {
        appendLog("Response Code: " + statusCode);
    }
});

katchaDialogBuilder.setTimeout(10000, new KatchaDialog.TimeoutCallback() {
    @Override
    public void onTimeout() {
        appendLog("Timeout Happens!");
    }
});
```


##### Config params


|Name|Values/Type|Required|Default|Description|
|--|---|---|---|---|
|`siteKey`|String|**Yes**|-|This is your sitekey, this allows you to load challenges. If you need a sitekey, please visit [Katcha](https://docs.katcha.eu/), and sign up to get your sitekey.|
|`domain`|String|**Yes**|-|-|
|`challenge_url`|String|**Yes**|Set with `setChallengeUrl`|Url that contains katcha challenge |
|`theme`|String|**No**|`"light"`|Will set theme of widget|
|`bg_color`|String|**No**|`""`|Note: if you set this propery to `""` `bg_color` will be `transparent`| 


#### Verify the completed challenge

After retrieving a `token`, you should pass it to your backend in order to verify the validity of the token by doing a [server side check](https://docs.katcha.eu#verify-the-user-response-server-side) using the Katcha secret linked to your sitekey.
