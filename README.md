# Notification Shade Widget

Your phone's notification shade, on your home screen.

Works on Android 14 and newer. Built for Android 17 and tested on a Pixel 10 Pro.

[Download the latest version](https://github.com/Greek-Toga/Notification-Shade-Widget/releases/latest) · [All releases](https://github.com/Greek-Toga/Notification-Shade-Widget/releases) · [What's changed](CHANGELOG.md)

A home screen widget for Android that shows your notification shade without pulling it down. Same notifications, same order, same groups. Tap one and it opens exactly as it would from the shade.

## Pictures

<p align="center"><img src="docs/images/hero.png" alt="Two phones with the widget on their home screens, one in dark mode and one in light mode" width="800"></p>

| | | |
|:-:|:-:|:-:|
| <img src="docs/images/widget-home.png" width="230" alt="The widget on a home screen, slightly see-through, showing two chats, a doorbell alert, a mail group, a calendar reminder and a news bundle"> | <img src="docs/images/widget-full.png" width="230" alt="A delivery notification opened with its arrow, showing the full text, a picture and its buttons"> | <img src="docs/images/widget-group.png" width="230" alt="A chat app's group opened to show three conversations, each with a delete button"> |
| On the home screen | A notification opened in full | A group opened,<br>delete buttons on |
| <img src="docs/images/widget-reply.png" width="230" alt="The small reply box over the home screen, with a message being typed"> | <img src="docs/images/widget-light.png" width="230" alt="The widget in light mode with a solid background and delete buttons"> | <img src="docs/images/phone-choose-apps.png" width="230" alt="The Choose apps screen with a search box and a checkbox for each app"> |
| Replying without leaving<br>the home screen | Light mode, solid background,<br>delete buttons on | Choosing which apps appear |

<p align="center"><img src="docs/images/phone-setup.png" alt="The app's settings screen from top to bottom, shown on three phones" width="800"><br>Settings, from top to bottom</p>

These pictures are drawings of the app made for this page. The apps, people and messages in them are made up.

## What it does

- Shows every notification in the shade, in the shade's order: calls, priority conversations, conversations, alerting, then silent.
- Groups show as one card with a count and an arrow. Tap the arrow to expand or collapse the group, or tap its header to open the app.
- Pixel's Promotions, News, Social and Recommendations bundles are grouped the same way.
- Tapping a notification opens it. If the shade would clear it on tap, the widget clears it too.
- A notification with more to show has a small arrow. Tap it to see the full text and any picture. A chat with one person shows all its unread messages. A channel or group shows only its newest message in full, so a busy news channel doesn't bury it under hours of older posts.
- Colors come from your wallpaper (Material You), and light and dark mode follow your phone.

These are off until you turn them on in the app:

- Solid background, for a widget that isn't see-through.
- Action buttons, such as Reply, Mark as read or Archive, on an opened notification. Reply opens a small box to type in, because Android doesn't allow a text box inside a widget.
- Delete buttons. Every notification the shade lets you clear gets a small X. Deleting it removes it from the shade too.

And one more setting, "Choose apps", lists every app with notifications turned on, with a search box at the top. All of them start checked. Uncheck an app to keep it out of the widget.

## Why it exists

The notification shade sits one swipe away, and that swipe adds up. Checking what came in means pulling the shade down and pushing it back up, many times a day.

This widget started as a personal project for one Pixel phone, with a single rule: the home screen should show exactly what the shade shows. Not a summary. Not a list sorted some other way. The same cards, in the same order, opening the same way. Every version since has been tested by holding the widget up against the real shade and fixing whatever didn't match.

## Who it's for

- People who follow busy chats and news channels and want the latest at a glance.
- Anyone using a large phone, a foldable or a tablet, where the top edge of the screen is a stretch for one hand.
- People who find the swipe down from the very top of the screen awkward or hard. A tap on the home screen is easier.
- Phones that spend the day on a stand or a desk, where a glance beats picking the phone up.
- Anyone who wants a calmer home screen. Apps you uncheck stay out of the widget while still showing in the real shade.

## Requirements

- Android 14 or newer. Built for Android 17 and tested on a Pixel 10 Pro.
- A home screen app that supports widgets.
- You install it from the APK, as explained below.

## Install

1. On your phone, download the APK from the [latest release](https://github.com/Greek-Toga/Notification-Shade-Widget/releases/latest) and open it. If asked, allow installs from your browser or Files app, then tap Install. If Play Protect warns about an unknown app, choose to install anyway.
2. Open Notification Shade Widget and tap "Open notification access", then turn it on.
3. If that switch is greyed out, go back and tap "Open App info". Tap the ⋮ menu in the top right, choose "Allow restricted settings", confirm, then repeat step 2.
4. Tap "Add widget to home screen". Long-press the widget to resize it.

### Updating

Install the newer APK over the old one. Your settings and widget stay in place.

## Good to know

- Music and video players aren't shown. Android puts them in Quick Settings rather than the notification list.
- Android hides one-time passcodes from apps like this one, so 2FA codes show as hidden.
- Notifications with fully custom layouts show as plain title and text.
- The widget shows what each app writes in its notification. Some chat apps briefly post a placeholder such as "Message" or "Photo" before the real text arrives, and the widget shows that placeholder too.
- The see-through background can't blur the wallpaper the way the real shade does. Android doesn't let widgets do that.

## Privacy

The app reads your notifications only to draw the widget. It has no internet permission, so nothing it reads can leave your phone. It also reads the list of installed apps, which the "Choose apps" screen needs. Only install the APK from this page or from someone you trust.

## Building from source

`build.sh` builds the APK with `aapt`, `javac`, `dx`, `zipalign` and `apksigner`, without Gradle. It expects:

- Android platform jars at `/opt/asdk/android-34.jar` (resource linking) and `/opt/asdk/android-37.jar` (compiling)
- a signing keystore, given through the `SIGN_KS`, `SIGN_PASS` and `SIGN_ALIAS` environment variables. The release key isn't in this repository. A build signed with a different key can't update the release APK; uninstall it first.

## How it works

- `NotifListener` hears every change to the notification shade and asks the widget to redraw. A burst of notifications makes one redraw.
- `ShadeModel` works out what the shade shows: which notifications are visible, how they're grouped and in what order.
- `WidgetRenderer` builds the widget from that list and hands it to the home screen.
- `TrampolineActivity` receives every tap on the widget. Android only lets an app open another app's screen while it's in the foreground, and this invisible screen puts it there for a moment.
- `ReplyActivity` is the small box for typing a reply. It hands your text to the original app the same way the shade does.

## My other apps

- [AA Notification Shade](https://github.com/Greek-Toga/AA-Notification-Shade): your notification shade as large, full cards on the Android Auto screen.
- [AA Notification Pop-Ups](https://github.com/Greek-Toga/AA-Notification-Pop-Ups): every notification as a message in Android Auto's own pop-ups and list.

## Credits

- No outside libraries. The app uses only what Android provides.

Notification Shade Widget is an independent project and isn't affiliated with or endorsed by Google. Android and Pixel are trademarks of Google LLC.
