package com.example.myapplication;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    BluetoothAdapter bluetoothAdapter;
    BluetoothSocket socket;
    OutputStream outputStream;

    Button scan;
    ListView listDevices;
    View btStatus;
    TextView txtBtStatus;

    FrameLayout joystickLayout;
    JoystickView joystick;

    ImageButton btnFrontLight, btnRearLight, btnDortluLight;

    boolean isFrontOn = false;
    boolean isRearOn = false;
    boolean isDortluOn = false;

    ArrayList<String> deviceList = new ArrayList<>();
    ArrayList<BluetoothDevice> devices = new ArrayList<>();

    UUID uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    // Bluetooth cihaz bulma
    BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (ActivityCompat.checkSelfPermission(MainActivity.this,
                        Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }

                if (device.getName() != null && !deviceList.contains(device.getName() + "\n" + device.getAddress())) {
                    deviceList.add(device.getName() + "\n" + device.getAddress());
                    devices.add(device);

                    ArrayAdapter<String> adapter =
                            new ArrayAdapter<>(MainActivity.this,
                                    android.R.layout.simple_list_item_1,
                                    deviceList);
                    listDevices.setAdapter(adapter);
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // --- VIEW BAĞLANTILARI ---
        scan = findViewById(R.id.btnScan);
        listDevices = findViewById(R.id.listDevices);
        btStatus = findViewById(R.id.btStatus);
        txtBtStatus = findViewById(R.id.txtBtStatus);
        joystickLayout = findViewById(R.id.joystick);

        btnFrontLight = findViewById(R.id.btnFrontLight);
        btnRearLight = findViewById(R.id.btnRearLight);
        btnDortluLight = findViewById(R.id.btnDortluLight);

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        requestBluetoothPermission();

        // Başlangıçta kırmızı
        btStatus.setBackgroundResource(R.drawable.bt_red);
        txtBtStatus.setText("Bağlı değil");

        // joystick oluştur
        joystick = new JoystickView(this);
        joystickLayout.addView(joystick);

        joystick.setListener((angle, power) -> {
            if (power < 0.2) {
                send("S"); // stop
                return;
            }

            if (angle > -45 && angle <= 45)
                send("R"); // sağ
            else if (angle > 45 && angle <= 135)
                send("F"); // ileri
            else if (angle > -135 && angle <= -45)
                send("B"); // geri
            else
                send("L"); // sol
        });

        // --- Bluetooth Tara ---
        scan.setOnClickListener(v -> scanDevices());

        // cihaz seç
        listDevices.setOnItemClickListener((parent, view, position, id) -> connectDevice(position));

        // receiver kayıt
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        registerReceiver(receiver, filter);

        // --- FAR BUTONLARI ---
        btnFrontLight.setOnClickListener(v -> {
            if (isFrontOn) {
                send("w");
                isFrontOn = false;
            } else {
                send("W");
                isFrontOn = true;
            }
        });

        btnRearLight.setOnClickListener(v -> {
            if (isRearOn) {
                send("u");
                isRearOn = false;
            } else {
                send("U");
                isRearOn = true;
            }
        });

        btnDortluLight.setOnClickListener(v -> {
            if (isDortluOn) {
                send("x");
                isDortluOn = false;
            } else {
                send("X");
                isDortluOn = true;
            }
        });
    }

    // Bluetooth izinleri
    void requestBluetoothPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN,
                        Manifest.permission.ACCESS_FINE_LOCATION
                }, 1);
    }

    // Bluetooth tarama (eşleşmiş + discovery)
    void scanDevices() {
        deviceList.clear();
        devices.clear();

        // Eşleşmiş cihazları listele
        Set<BluetoothDevice> paired = bluetoothAdapter.getBondedDevices();
        for (BluetoothDevice device : paired) {
            if (!deviceList.contains(device.getName() + "\n" + device.getAddress())) {
                deviceList.add(device.getName() + "\n" + device.getAddress());
                devices.add(device);
            }
        }

        // Discovery ile aktif cihazlar
        if (bluetoothAdapter.isDiscovering())
            bluetoothAdapter.cancelDiscovery();
        bluetoothAdapter.startDiscovery();

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, deviceList);
        listDevices.setAdapter(adapter);

        Toast.makeText(this, "Bluetooth taranıyor...", Toast.LENGTH_SHORT).show();
    }

    // Bluetooth bağlan
    void connectDevice(int position) {
        try {
            BluetoothDevice device = devices.get(position);

            if (ActivityCompat.checkSelfPermission(this,
                    Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return;
            }

            socket = device.createRfcommSocketToServiceRecord(uuid);
            bluetoothAdapter.cancelDiscovery();
            socket.connect();
            outputStream = socket.getOutputStream();

            // BAĞLANTI BAŞARILI → YEŞİL
            btStatus.setBackgroundResource(R.drawable.bt_green);
            txtBtStatus.setText("Bağlandı");

        } catch (Exception e) {
            e.printStackTrace();

            btStatus.setBackgroundResource(R.drawable.bt_red);
            txtBtStatus.setText("Bağlantı Hatası");

            Toast.makeText(this, "Bağlantı Hatası", Toast.LENGTH_SHORT).show();
        }
    }

    // veri gönder
    void send(String s) {
        try {
            if (outputStream != null)
                outputStream.write(s.getBytes());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(receiver);
    }
}