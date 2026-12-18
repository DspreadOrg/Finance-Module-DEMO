package com.dspread.moduletestdemo;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class SerialPortManagerActivity extends AppCompatActivity {
    private SPDaemonClient spDaemonClient;
    private int serialFd = -1;
    private Button btnConfig; // Configure serial port button
    private Button btnOpen; // Open serial port button
    private Button btnSend; // Send data button
    private EditText etSendData; // Send data input field
    private TextView tvReceiveData;
    private SPDaemonClient spClient;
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
        btnOpen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                initService();
            }
        });
        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
//                4D00062110000500007F
                sendData(hexStringToBytes("04010031dedd"));
//                sendData(hexStringToBytes("4D00062110000500007F"));
            }
        });
        // Initialize client
        spDaemonClient = new SPDaemonClient(this);
        initService();
    }

    private void initService(){
        // Bind the service
        spDaemonClient.bindService(new SPDaemonClient.ServiceConnectionListener() {
            @Override
            public void onServiceConnected() {
                runOnUiThread(() -> {
                    Toast.makeText(SerialPortManagerActivity.this,
                            "Service connected successfully", Toast.LENGTH_SHORT).show();
                    // Open serial port after successful connection
                    openSerialPortlistener();
                });
            }

            @Override
            public void onServiceDisconnected() {
                runOnUiThread(() -> {
                    Toast.makeText(SerialPortManagerActivity.this,
                            "Service disconnected", Toast.LENGTH_SHORT).show();
                    serialFd = -1;
                });
            }

            @Override
            public void onServiceFailed() {
                runOnUiThread(() -> {
                    Toast.makeText(SerialPortManagerActivity.this,
                            "Failed to connect to service", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onDataReceived(String hexData) {
                Log.w("hexData","hexData=="+hexData);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        tvReceiveData.setText(hexData);
                    }
                });

            }
        });
    }

    private void openSerialPortlistener() {
        // Open serial port (example: /dev/ttyS0, baud rate 115200)
        serialFd = spDaemonClient.openSerialPort();
        if (serialFd >= 0) {
            Toast.makeText(this, "Serial port opened successfully", Toast.LENGTH_SHORT).show();

        } else {
            Toast.makeText(this, "Failed to open serial port", Toast.LENGTH_SHORT).show();
        }
    }



    /**
     * Send data
     */
    private void sendData(byte[] data) {
        if (serialFd >= 0) {
            int result = spDaemonClient.writeData(data);
            if (result >= 0) {
                Log.w("sendData","sendData=="+result);
                // Sent successfully
                Toast.makeText(SerialPortManagerActivity.this,"Sent successfully",Toast.LENGTH_SHORT).show();
            } else {
                // Failed to send
                Log.w("sendData","sendData=2="+result);
                Toast.makeText(SerialPortManagerActivity.this,"Failed to send",Toast.LENGTH_SHORT).show();

            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Close serial port
        if (serialFd >= 0) {
            spDaemonClient.closeSerialPort(serialFd);
        }
        // Unbind the service
        if (spDaemonClient != null) {
            spDaemonClient.unbindService();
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

}