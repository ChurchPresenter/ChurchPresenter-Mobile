# Google Cast trial

Shows the slide on a TV with Google Cast built in, or a Chromecast. The TV opens the page here, and the
Android app sends it each slide. `cast.js` receives them; the page itself is `:live-output`'s
(`files/present/`), put together by `serve.py`.

The TV needs internet: the page has to load Google's own library.

## Trying it

1. Run `python3 cast-receiver/serve.py`. It prints the page's address.
2. At [cast.google.com/publish](https://cast.google.com/publish), add a **Custom Receiver** with that address,
   and add the TV's serial number. Wait 15 minutes, then unplug the TV and plug it back in.
3. Put the application ID in `local.properties` as `cast.app.id=XXXXXXXX`, then build and install the app.
4. In standalone mode, open Settings → Display and tap **Choose a TV**.

If this computer's address changes, change it in the console too.

## Publishing

A published app works on every Cast TV, with no serial numbers, but its page has to be on HTTPS.
`python3 cast-receiver/serve.py --export ../ChurchPresenter-Website/public/cast` writes the page into the
website. Run it again after changing `cast.js` or `:live-output`'s page: the website holds a copy.
