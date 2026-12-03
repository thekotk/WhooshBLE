package com.whoosh.ble;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private LinearLayout root;

    private void addText(String text, int size) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(Color.BLACK);
        view.setPadding(16, 12, 16, 12);
        root.addView(view);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 16, 16, 16);

        addText("Whoosh BLE — диагностика", 22);
        addText("Устройство: WSH864239042039080AA5441", 16);
        addText("Адрес: 04:ED:A1:92:AF:75", 14);
        addText("Профиль по данным nRF Connect:", 18);
        addText("FEE0 / FEEO → FEE1", 14);
        addText("1C18 → 3D2A, 9F2A, 572A", 14);
        addText("E018 → DD1A, DD2A", 14);
        addText("Команды устройству не отправляются.", 14);
        addText("Это пока информационный экран, не управление самокатом.", 14);

        setContentView(root);
    }
}
