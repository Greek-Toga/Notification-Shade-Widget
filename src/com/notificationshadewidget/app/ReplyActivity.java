package com.notificationshadewidget.app;

import android.app.Activity;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Small pop-up for typing a reply. Android does not allow a text box inside a home screen widget,
 * so tapping Reply in the widget opens this over the home screen instead. Sending hands the text
 * to the app exactly as the shade's own reply box does.
 */
public class ReplyActivity extends Activity {

    private static final String TAG = "ShadeWidget";

    private String key;
    private int index;
    private String actionTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reply);

        Intent in = getIntent();
        key = in.getStringExtra(WidgetRenderer.EXTRA_KEY);
        index = in.getIntExtra(WidgetRenderer.EXTRA_INDEX, -1);
        actionTitle = in.getStringExtra(WidgetRenderer.EXTRA_TITLE);

        StatusBarNotification sbn = NotifListener.findActive(key);
        NotifActions.Act act = sbn == null ? null
                : NotifActions.pick(sbn.getNotification(), index, actionTitle);
        if (act == null || act.reply == null) {
            Toast.makeText(this, "That notification is gone.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Who you're replying to, and what they last said.
        WidgetRenderer.Content c = WidgetRenderer.content(sbn);
        CharSequence who = !TextUtils.isEmpty(c.title) ? c.title : WidgetRenderer.appName(this, sbn);
        ((TextView) findViewById(R.id.reply_to)).setText(who);
        TextView last = findViewById(R.id.reply_context);
        if (TextUtils.isEmpty(c.text)) {
            last.setVisibility(View.GONE);
        } else {
            last.setText(c.text);
        }

        final EditText input = findViewById(R.id.reply_input);
        CharSequence hint = act.reply.getLabel();
        input.setHint(TextUtils.isEmpty(hint) ? actionTitle : hint);

        final Button send = findViewById(R.id.reply_send);
        send.setEnabled(false);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                send.setEnabled(s.toString().trim().length() > 0);
            }
        });
        send.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                send(input.getText().toString().trim());
            }
        });
        findViewById(R.id.reply_cancel).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        input.requestFocus();
    }

    private void send(String text) {
        if (text.length() == 0) return;
        // Look the notification up again: it may have changed while you were typing.
        StatusBarNotification sbn = NotifListener.findActive(key);
        NotifActions.Act act = sbn == null ? null
                : NotifActions.pick(sbn.getNotification(), index, actionTitle);
        if (act == null || act.reply == null) {
            Toast.makeText(this, "Couldn't send: that notification is gone.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        try {
            Intent fill = new Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
            Bundle results = new Bundle();
            results.putCharSequence(act.reply.getResultKey(), text);
            RemoteInput.addResultsToIntent(act.inputs, fill, results);
            RemoteInput.setResultsSource(fill, RemoteInput.SOURCE_FREE_FORM_INPUT);
            act.intent.send(this, 0, fill, null, null, null, TrampolineActivity.launchOptions());
        } catch (PendingIntent.CanceledException | RuntimeException e) {
            Log.w(TAG, "reply failed", e);
            Toast.makeText(this, "Couldn't send the reply.", Toast.LENGTH_LONG).show();
        }
        NotifListener.requestRender(this, false);
        finish();
    }
}
