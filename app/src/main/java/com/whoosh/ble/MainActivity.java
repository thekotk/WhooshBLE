package com.example.whooshble;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private BluetoothAdapter adapter;
    private BluetoothLeScanner scanner;
    private BluetoothGatt gatt;
    private ArrayAdapter<String> deviceAdapter;
    private final Map<String,BluetoothDevice> devices = new LinkedHashMap<>();
    private LinearLayout root, servicesBox;
    private TextView status, log;
    private EditText hexInput;
    private BluetoothGattCharacteristic selected;
    private static final int REQ = 41;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
        BluetoothManager manager = (BluetoothManager)getSystemService(BLUETOOTH_SERVICE);
        adapter = manager.getAdapter();
        requestNeededPermissions();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(1); root.setPadding(24,24,24,24);
        root.setBackgroundColor(0xFFF4F6F8); scroll.addView(root); setContentView(scroll);
        TextView title = new TextView(this); title.setText("Whoosh BLE Controller"); title.setTextSize(24); title.setTextColor(0xFF14202B); title.setPadding(0,0,0,14); root.addView(title);
        status = new TextView(this); status.setText("Статус: не подключено"); status.setTextSize(16); root.addView(status);
        Button scan = button("Найти BLE-устройства"); scan.setOnClickListener(v -> startScan()); root.addView(scan);
        ListView list = new ListView(this); deviceAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1); list.setAdapter(deviceAdapter);
        list.setOnItemClickListener((p,v,pos,id) -> connect(new ArrayList<>(devices.values()).get(pos))); root.addView(list,new LinearLayout.LayoutParams(-1,260));
        TextView profile = new TextView(this); profile.setText("Профиль Whoosh (по данным nRF Connect)\\nFEE0/FEEO → FEE1\\n1C18 → 3D2A, 9F2A, 572A\\nE018 → DD1A, DD2A\\nКоманды не отправляются автоматически."); profile.setTextSize(13); profile.setPadding(0,16,0,8); root.addView(profile);\n        TextView svcTitle = new TextView(this); svcTitle.setText("Сервисы и характеристики"); svcTitle.setTextSize(18); svcTitle.setPadding(0,18,0,8); root.addView(svcTitle);
        servicesBox = new LinearLayout(this); servicesBox.setOrientation(1); root.addView(servicesBox);
        hexInput = new EditText(this); hexInput.setSingleLine(true); hexInput.setHint("Данные HEX, например: 01 02 FF"); root.addView(hexInput);
        Button write = button("Записать в выбранную характеристику"); write.setOnClickListener(v -> writeSelected()); root.addView(write);
        log = new TextView(this); log.setTextSize(12); log.setTextColor(0xFF344054); log.setPadding(0,18,0,20); root.addView(log);
        addLog("Готово. Выберите устройство после сканирования.");
    }

    private Button button(String text) { Button b = new Button(this); b.setText(text); return b; }
    private void requestNeededPermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            ArrayList<String> p = new ArrayList<>();
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)!=PackageManager.PERMISSION_GRANTED) p.add(Manifest.permission.BLUETOOTH_SCAN);
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED) p.add(Manifest.permission.BLUETOOTH_CONNECT);
            if (!p.isEmpty()) requestPermissions(p.toArray(new String[0]), REQ);
        } else if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ);
        }
    }

    private void startScan() {
        if (adapter == null || !adapter.isEnabled()) { addLog("Включите Bluetooth на телефоне."); return; }
        try {
            devices.clear(); deviceAdapter.clear(); scanner = adapter.getBluetoothLeScanner();
            scanner.startScan(callback); status.setText("Статус: поиск устройств…");
            new Handler().postDelayed(() -> { try { if(scanner!=null) scanner.stopScan(callback); } catch(Exception ignored){} status.setText("Статус: поиск завершён"); }, 12000);
            addLog("Сканирование BLE запущено на 12 секунд.");
        } catch (SecurityException e) { addLog("Нет разрешения Bluetooth. Перезапустите приложение и разрешите доступ."); }
    }

    private final ScanCallback callback = new ScanCallback() {
        @Override public void onScanResult(int type, ScanResult result) {
            runOnUiThread(() -> {
                BluetoothDevice d = result.getDevice(); String address;
                try { address=d.getAddress(); } catch(SecurityException e){ return; }
                if (!devices.containsKey(address)) {
                    devices.put(address,d); String name;
                    try { name=d.getName(); } catch(SecurityException e){ name=null; }
                    deviceAdapter.add((name==null || name.isEmpty()?"Без имени":name)+"\n"+address+"  RSSI "+result.getRssi());
                }
            });
        }
        @Override public void onScanFailed(int error) { runOnUiThread(() -> addLog("Ошибка сканирования: "+error)); }
    };

    private void connect(BluetoothDevice device) {
        try {
            if (gatt != null) { gatt.disconnect(); gatt.close(); }
            status.setText("Статус: подключение…"); gatt = device.connectGatt(this,false,gattCallback, BluetoothDevice.TRANSPORT_LE);
            addLog("Подключение к устройству…");
        } catch (SecurityException e) { addLog("Нет разрешения Bluetooth Connect."); }
    }

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @Override public void onConnectionStateChange(BluetoothGatt g, int statusCode, int newState) {
            runOnUiThread(() -> {
                if (newState==BluetoothProfile.STATE_CONNECTED) { status.setText("Статус: подключено"); addLog("Подключено. Запрашиваю сервисы…"); try { g.discoverServices(); } catch(SecurityException e){} }
                else if (newState==BluetoothProfile.STATE_DISCONNECTED) { status.setText("Статус: отключено"); addLog("Соединение закрыто (код "+statusCode+")."); }
            });
        }
        @Override public void onServicesDiscovered(BluetoothGatt g, int statusCode) {
            runOnUiThread(() -> showServices(g));
        }
        @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c, int statusCode) {
            byte[] val=c.getValue(); runOnUiThread(() -> addLog("READ "+c.getUuid()+": "+toHex(val)));
        }
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            byte[] val=c.getValue(); runOnUiThread(() -> addLog("NOTIFY "+c.getUuid()+": "+toHex(val)));
        }
        @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int statusCode) {
            runOnUiThread(() -> addLog("Запись: "+(statusCode==BluetoothGatt.GATT_SUCCESS?"успешно":"ошибка "+statusCode)));
        }
    };

    private void showServices(BluetoothGatt g) {
        servicesBox.removeAllViews(); selected=null;
        try {
            for (BluetoothGattService s:g.getServices()) {
                TextView heading=new TextView(this); heading.setText("Сервис: "+s.getUuid()); heading.setTextSize(13); heading.setPadding(0,12,0,4); servicesBox.addView(heading);
                for (BluetoothGattCharacteristic c:s.getCharacteristics()) {
                    int props=c.getProperties();
                    String flags=((props & 2)!=0?"READ ":"")+((props & 8)!=0?"WRITE ":"")+((props & 4)!=0?"WRITE_NO_RESPONSE ":"")+((props & 16)!=0?"NOTIFY ":"")+((props & 32)!=0?"INDICATE ":"");
                    Button item=button(c.getUuid()+"\n"+flags);
                    item.setTextSize(11); item.setOnClickListener(v -> { selected=c; addLog("Выбрано: "+c.getUuid()); if((props & 2)!=0) try { g.readCharacteristic(c); } catch(SecurityException e){} if((props & 16)!=0 || (props & 32)!=0) enableNotify(g,c); });
                    servicesBox.addView(item);
                }
            }
            addLog("Найдено сервисов: "+g.getServices().size());
        } catch(Exception e) { addLog("Ошибка чтения сервисов: "+e.getMessage()); }
    }

    private void enableNotify(BluetoothGatt g, BluetoothGattCharacteristic c) {
        try {
            g.setCharacteristicNotification(c,true);
            BluetoothGattDescriptor d=c.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"));
            if(d!=null) { d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE); g.writeDescriptor(d); }
            addLog("Подписка на уведомления включена (если поддерживается устройством).");
        } catch(Exception e) { addLog("Не удалось включить уведомления: "+e.getMessage()); }
    }

    private void writeSelected() {
        if(gatt==null || selected==null) { addLog("Сначала подключитесь и выберите характеристику."); return; }
        try {
            String[] parts=hexInput.getText().toString().trim().split("[ ,;]+"); byte[] data=new byte[parts.length];
            for(int i=0;i<parts.length;i++) data[i]=(byte)Integer.parseInt(parts[i].replace("0x",""),16);
            int p=selected.getProperties();
            if((p & 8)==0 && (p & 4)==0) { addLog("У характеристики нет свойства записи."); return; }
            selected.setWriteType((p & 4)!=0?BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE:BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            selected.setValue(data); gatt.writeCharacteristic(selected); addLog("Отправка: "+toHex(data));
        } catch(Exception e) { addLog("Неверный HEX или ошибка записи: "+e.getMessage()); }
    }

    private String toHex(byte[] b) { if(b==null)return ""; StringBuilder s=new StringBuilder(); for(byte x:b)s.append(String.format("%02X ",x)); return s.toString().trim(); }
    private void addLog(String s) { if(log!=null) log.append("• "+s+"\n"); }
    @Override protected void onDestroy() { super.onDestroy(); try { if(scanner!=null) scanner.stopScan(callback); if(gatt!=null){gatt.disconnect();gatt.close();} } catch(Exception ignored){} }
  }
