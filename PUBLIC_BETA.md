# Public beta

Anyone can test the app before it is released. People join by themselves at
[churchpresenter.org/beta](https://www.churchpresenter.org/beta/), and the stores
handle the rest: there is no list of testers to keep.

| | Android | iPhone and iPad |
|---|---|---|
| Where people join | Google Play open testing | TestFlight public link |
| How builds reach them | the `beta` track | the external group **Public Beta** |
| Review | Google may review an update | Apple reviews the first build of each version, and every release here is a new version |

## What happens by itself

Every Sunday, Tuesday and Thursday at 23:17 UTC, **Store Release** (`.github/workflows/store-release.yml`):

1. looks for changes in the app since the last public beta, and stops if there are none;
2. writes the "what to test" notes from the pull request titles (`.github/ci/beta_notes.py`);
3. builds both apps and uploads them;
4. gives the Android build to open testing, and the iOS build to the TestFlight group and to beta review
   (`fastlane/Fastfile`);
5. tags the commit. The line `Public beta: yes` in the tag marks where the next one starts from. It is written
   only when both stores took the build, so after a failure the next run tries again.

Testers read the pull request titles, so write them for people who use the app.

**Production is never touched by this.** Promoting a beta stays a decision made in the store consoles.

## Setting it up, once

Do these in order. Nothing is scheduled until step 5.

1. **Play Console** → Testing → **Open testing**: choose the countries, add a feedback address and save.
2. **App Store Connect** → the app → **TestFlight**:
   - **Test Information**: the beta description, a feedback email and the review contact. No sign-in is
     needed. Tell the reviewer to pick standalone mode, which works without a desktop.
   - **External Testing → +**: create a group named exactly `Public Beta`. For another name, set the repository
     variable `TESTFLIGHT_BETA_GROUP` to it.
3. **Actions → Store Release → Run workflow**, with **Public beta** ticked. Wait for both reviews.
4. In the TestFlight group, turn on the **public link**. Put it and Play's opt-in link in the website's
   `src/data/mobileBeta.ts`. Play's is
   `https://play.google.com/apps/testing/com.church.presenter.churchpresentermobile`; open it first to check
   that it works.
5. Turn on the scheduled runs:

   ```bash
   gh variable set SCHEDULED_BETA --repo ChurchPresenter/ChurchPresenter-Mobile --body true
   ```

## Running it

- **A beta right now**: Store Release with **Public beta** ticked.
- **Write the notes yourself**: fill in **Public beta notes** on that run, with `|` between lines. They replace
  the pull request titles for that run only.
- **Pause the scheduled ones**: set `SCHEDULED_BETA` to `false`.
- **Stop new people joining**: turn off the public link in TestFlight, pause open testing in Play Console, and
  empty both links in the website's `mobileBeta.ts`.
- **A TestFlight build stops working after 90 days.** The scheduled runs keep ahead of that unless they are paused or
  nothing changes for that long.
- **Which build a report is about**: Contact us and Sentry both carry the app's version, and
  `git show 1.0.42` says whether that build was a public beta.
