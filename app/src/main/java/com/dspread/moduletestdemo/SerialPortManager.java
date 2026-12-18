package com.dspread.moduletestdemo;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.InputStream;
//import android.serialport.SerialPort;
import android.util.Log;

import android_serialport_api.SerialPort;


public class SerialPortManager {
    private static final String TAG = "SerialPortManager";
    private SerialPort mSerialPort;
    private OutputStream mOutputStream;
    private InputStream mInputStream;
    private ReadThread mReadThread;
    private String realDatas = "";
    // Serial port configuration
    private static final String SERIAL_PORT_PATH = "/dev/ttyS1"; // Serial port path
    private static final int BAUD_RATE = 115200; // Baud rate (set according to actual device configuration)

    // Open serial port
    public boolean openSerialPort() {
        try {

            File device = new File(SERIAL_PORT_PATH);
            mSerialPort = new SerialPort(device, BAUD_RATE, 0);

            mOutputStream = mSerialPort.getOutputStream();
            mInputStream = mSerialPort.getInputStream();
            // Start serial data read thread
            mReadThread = new ReadThread();
            mReadThread.start();
            Log.d(TAG, "Serial port opened successfully: " + SERIAL_PORT_PATH);

            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to open serial port", e);
            return false;
        }
    }


    // Close serial port
    public void closeSerialPort() {
        if (mReadThread != null) mReadThread.interrupt();
        if (mOutputStream != null) {
            try {
                mOutputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (mInputStream != null) {
            try {
                mInputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (mSerialPort != null) {
            mSerialPort.close();
            mSerialPort = null;
        }
        Log.d(TAG, "Serial port closed");
    }

    // Send data to serial port
    public void sendData(byte[] data) {
        if (mOutputStream == null) {
            Log.e(TAG, "Serial output stream not initialized");
            return;
        }

        try {
            realDatas = "";
            mOutputStream.write(data);
            mOutputStream.flush();
            Log.d(TAG, "Data sent successfully: " + new String(data));
        } catch (IOException e) {
            Log.e(TAG, "Failed to send data", e);
        }
    }

    // ********** 1. Define callback interface for serial data reception **********
    public interface OnSerialDataReceivedListener {
        // Pass hex string (core display data); optionally pass raw byte array/string
        void onDataReceived(String hexData);
    }

    private OnSerialDataReceivedListener mDataReceivedListener;

    public void setOnSerialDataReceivedListener(OnSerialDataReceivedListener listener) {
        this.mDataReceivedListener = listener;
    }

    // Serial data read thread (receives data returned by the device)
    private class ReadThread extends Thread {
        @Override
        public void run() {
            super.run();
            while (true) {
                int size;
                byte[] buffer = new byte[2048];
                try {
                    if (mInputStream == null) return;
                    size = mInputStream.read(buffer);
                    if (size > 0) {
                        byte[] realData = new byte[size]; // Create an array holding only valid data
                        // Copy size bytes from position 0 of buffer to position 0 of realData
                        System.arraycopy(buffer, 0, realData, 0, size);

                        // Process received data (example: convert to string and print)
                        realDatas += bytesToHex(realData);
                        Log.d(TAG, "Received serial data: " + bytesToHex(realData));
                        // Data can be passed to the UI layer via interface callback
                    }
                } catch (IOException e) {
                    Log.e(TAG, "Failed to read serial data", e);
                    return;
                }
                mDataReceivedListener.onDataReceived(realDatas);
            }
        }
    }


    private static final char[] HEX_CHAR = {'0', '1', '2', '3', '4', '5', '6', '7',
            '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'}; // Hex character set

    private String bytesToHex(byte[] bytes) {
        char[] buf = new char[bytes.length * 2];
        int index = 0;
        for (byte b : bytes) {
            // Convert high 4 bits to character
            buf[index++] = HEX_CHAR[(b & 0xF0) >> 4];
            // Convert low 4 bits to character
            buf[index++] = HEX_CHAR[b & 0x0F];
        }
        return new String(buf);
    }

    // Get singleton instance
    public static SerialPortManager getInstance() {
        return Holder.INSTANCE;
    }

    private static class Holder {
        private static final SerialPortManager INSTANCE = new SerialPortManager();
    }
}


