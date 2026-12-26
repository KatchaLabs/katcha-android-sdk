## Android SDK for Katcha

###### [Installation](#installation) | [Example](#display-a-katcha-challenge) | [Configs](#config-params)

This SDK provides a wrapper for [Katcha](https://docs.katcha.eu). You will need to configure a `site key` and a `secret key` from your katcha account in order to use it.


### Installation

Use JDK 17 and Android SDK 35 to build the sample and library.

```sh
./gradlew :app:assembleDebug :andsdk:assembleRelease
```

To use the SDK from source, copy the `andsdk` module into your Android project, add
`include(":andsdk")` to settings.gradle and add `implementation project(":andsdk")`
to the app dependencies. Declare `android.permission.INTERNET` in the app manifest.
The sample uses a test key. Set your own public site key and registered domain.
Keep the secret key on the server.

#### Display a Katcha challenge

The following snippet code will ask the user to complete a challenge. 

```java

KatchaDialog.KatchaListener katchaListener = new KatchaDialog.KatchaListener() {
    @Override
    public void onSuccess(String token) {
        Toast.makeText(MainActivity.this, "Puzzle Solved, Token Generated!",
                Toast.LENGTH_LONG).show();
        katchaDialog.dismiss();

        // Send the token to your backend for verification.
    }

    @Override
    public void onCancel() {
        katchaDialog.dismiss();
    }
};

KatchaDialog.Builder katchaDialogBuilder = new KatchaDialog.Builder(
    YOUR_API_SITE_KEY, DOMAIN, katchaListener);
katchaDialogBuilder.setChallengeUrl("https://widget.katcha.eu/show_challenge");
katchaDialog = katchaDialogBuilder.build();
katchaDialog.show(getSupportFragmentManager(), "katcha_dialog");
```
To set theme, bg_color or custom url you can instantiate dialog like this :

```java
KatchaDialog.Builder katchaDialogBuilder = new KatchaDialog.Builder(
    YOUR_API_SITE_KEY, DOMAIN, katchaListener);
katchaDialogBuilder.setTheme("dark"); //Optional
katchaDialogBuilder.setBackgroundColor("#7E7E7E"); //Optional
katchaDialogBuilder.setChallengeUrl(YOUR_URL); //Required HTTPS endpoint
katchaDialog = katchaDialogBuilder.build();
```

The timeout covers page loading. An HTTP 200 response does not indicate challenge completion. Use onSuccess and verify the token on your server.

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
