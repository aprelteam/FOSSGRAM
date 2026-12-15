# Updates

## 13.4.4 (7407) — current
- Upstream base: `TelegramMessenger/Telegram-Android` commit `7606ec2c479e52973bb7f6bee76ce30dfa925370`
  (version 13.4.4 / 7407).
- Updated sequentially through 13.4.1 (`f816ca5b092c3c0a6dd91532685c43e1c621f4be`),
  13.4.2 (`c5bb77e51fb7caee38d10000932cbdbef697b97d`), 13.4.3
  (`ac44f6f261e74c46f0775e87860fd06669e61b09`) and 13.4.4
  (`7606ec2c479e52973bb7f6bee76ce30dfa925370`) with the per-file three-way merge
  script `../dl/merge_step.py`.
- FOSS patches are preserved on every step; `python ../dl/verify_foss.py` passes all checks.
- Submodules `tinyasr` and `tinylid` were advanced to the upstream 13.4.3 revisions.
- `buildSrc` TL layer was synchronized to upstream (`LAYER = 236`; it had been stale at 233).
- Before building, refresh the submodule checkouts:
  `git submodule sync --recursive && git submodule update --init --recursive --depth=1 --jobs 4`.
  In particular, media3 1.11.1 (needed by the new `settings.gradle`) is only present
  after that step.
- Rebuilt as FOSSGRAM (`by.aprelteam.fossgram`) with the project's own Telegram API
  credentials; Telegram's sample `api_id = 4` is rejected at build time. The release
  workflow reads `TELEGRAM_API_ID` / `TELEGRAM_API_HASH` from repository secrets.
- Login errors from `auth.sendCode` are displayed, and the keep-alive notification service
  was moved to the `specialUse` foreground service type with a working boot/alarm restart.

In case there is an update to the newest version which is not published here or on F-Droid yet, either:
- The original Telegram did not release the source code. 
  - Find a way to annoy them on Github, [official Twitter](https://twitter.com/telegram), [Durov's Twitter](https://twitter.com/durov), etc until they do.
- The source code was released, but not yet merged here. 
  - This will inevitably happen, but maybe you can help!
