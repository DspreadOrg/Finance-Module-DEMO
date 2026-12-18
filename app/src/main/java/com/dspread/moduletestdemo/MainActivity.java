package com.dspread.moduletestdemo;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    private Button btnConfig; // Configure serial port button
    private Button btnOpen; // Open serial port button
    private Button btnSend; // Send data button
    private EditText etSendData; // Send data input field
    private TextView tvReceiveData;
    private SerialPortManager mSerialManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize views
        btnConfig = findViewById(R.id.btn_config);
        btnOpen = findViewById(R.id.btn_open);
        btnSend = findViewById(R.id.btn_send);
        etSendData = findViewById(R.id.et_send_data);
        tvReceiveData = findViewById(R.id.tv_Receive);

        // Set click listeners
        btnConfig.setOnClickListener(this);
        btnOpen.setOnClickListener(this);
        btnSend.setOnClickListener(this);

        // Initialize serial port manager
        mSerialManager = SerialPortManager.getInstance();
        mSerialManager.setOnSerialDataReceivedListener(new SerialPortManager.OnSerialDataReceivedListener() {
            @Override
            public void onDataReceived(String hexData) {
                // Serial read runs on a background thread; UI updates must switch to the main thread
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        // Update TextView to display data
                        tvReceiveData.setText("Received serial data (hex):\n" + hexData);
                    }
                });
            }

        });

    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_config) {

        } else if (id == R.id.btn_open) {
            boolean success = mSerialManager.openSerialPort();
            if (success) {
                Toast.makeText(this, "Serial port opened successfully", Toast.LENGTH_SHORT).show();
                btnSend.setEnabled(true);
            } else {
                Toast.makeText(this, "Failed to open serial port", Toast.LENGTH_SHORT).show();
                btnSend.setEnabled(false);
            }
        } else if (id == R.id.btn_send) {
            // Send data
            String sendStr = etSendData.getText().toString().trim();
            Log.w("sendStr", "sendStr: " + sendStr);
            if (sendStr.isEmpty()) {
                Toast.makeText(this, "Please enter data to send", Toast.LENGTH_SHORT).show();
                return;
            }
            tvReceiveData.setText("");

            mSerialManager.sendData(hexStringToBytes("4D00062110000500007F"));
            Toast.makeText(this, "Send data: " + sendStr, Toast.LENGTH_SHORT).show();
        }
    }

    // Utility method: convert hex string to byte array
    public static byte[] hexStringToBytes(String hexStr) {
        if (hexStr == null || hexStr.isEmpty()) {
            return new byte[0];
        }
        hexStr = hexStr.replaceAll("\\s+", ""); // Remove whitespace
        int len = hexStr.length();
        byte[] data = new byte[len / 2];
        try {
            for (int i = 0; i < len; i += 2) {
                data[i / 2] = (byte) Integer.parseInt(hexStr.substring(i, i + 2), 16);
            }
        } catch (NumberFormatException e) {
            Log.e("Main", "Failed to convert hex string to byte array", e);
            return new byte[0];
        }
        return data;
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Close serial port
        mSerialManager.closeSerialPort();
    }
}


