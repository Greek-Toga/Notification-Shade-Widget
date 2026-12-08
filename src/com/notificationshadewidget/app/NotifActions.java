package com.notificationshadewidget.app;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.os.Bundle;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * The buttons a notification offers (Reply, Mark as read, Answer...), in the order the shade
 * shows them. The widget and the tap handler both build the list with this class, so "button 2"
 * always means the same button to both.
 */
final class NotifActions {

    /** The shade shows at most three buttons. */
    static final int MAX = 3;

    static final class Act {
        CharSequence title;
        PendingIntent intent;
        RemoteInput[] inputs;   // everything the app asked for, sent back with a reply
        RemoteInput reply;      // the typed-text input, or null if this is a plain button
    }

    private NotifActions() {}

    static List<Act> list(Notification n) {
        List<Act> out = new ArrayList<>();
        if (n == null) return out;
        Bundle ex = n.extras;

        // Calls: the system draws Answer / Decline / Hang up itself from the call details.
        if (ex != null && ShadeModel.isCall(n)) {
            int type = ex.getInt(Notification.EXTRA_CALL_TYPE, 0);
            PendingIntent answer = ex.getParcelable(Notification.EXTRA_ANSWER_INTENT, PendingIntent.class);
            PendingIntent decline = ex.getParcelable(Notification.EXTRA_DECLINE_INTENT, PendingIntent.class);
            PendingIntent hangUp = ex.getParcelable(Notification.EXTRA_HANG_UP_INTENT, PendingIntent.class);
            if (type == 1) {                 // incoming
                add(out, "Decline", decline);
                add(out, "Answer", answer);
            } else if (type == 3) {          // being screened
                add(out, "Hang up", hangUp);
                add(out, "Answer", answer);
            } else {                         // ongoing
                add(out, "Hang up", hangUp);
            }
        }

        Notification.Action[] actions = n.actions;
        if (actions != null) {
            for (Notification.Action a : actions) {
                if (out.size() >= MAX) break;
                if (a == null || a.actionIntent == null || TextUtils.isEmpty(a.title)) continue;
                if (a.isContextual()) continue;   // smart suggestions, not the app's own buttons
                Act act = new Act();
                act.title = a.title.toString();
                act.intent = a.actionIntent;
                act.inputs = a.getRemoteInputs();
                if (act.inputs != null) {
                    for (RemoteInput ri : act.inputs) {
                        if (ri != null && ri.getAllowFreeFormInput()) { act.reply = ri; break; }
                    }
                }
                out.add(act);
            }
        }
        while (out.size() > MAX) out.remove(out.size() - 1);
        return out;
    }

    private static void add(List<Act> out, String title, PendingIntent pi) {
        if (pi == null) return;
        Act a = new Act();
        a.title = title;
        a.intent = pi;
        out.add(a);
    }

    /** Find the tapped button again. The title is checked in case the notification changed meanwhile. */
    static Act pick(Notification n, int index, String title) {
        List<Act> all = list(n);
        if (index >= 0 && index < all.size()) {
            Act a = all.get(index);
            if (title == null || title.contentEquals(a.title)) return a;
        }
        if (title != null) {
            for (Act a : all) if (title.contentEquals(a.title)) return a;
        }
        return null;
    }
}
