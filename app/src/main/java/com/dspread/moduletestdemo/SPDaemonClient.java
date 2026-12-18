package com.dspread.moduletestdemo;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;

import com.dspread.sp.ISPListener;
import com.dspread.sp.ISPManager;



public class SPDaemonClient {
    private Context context;
    private ISPManager ispManager;
    private boolean isBound = false;
    
    // Service connection callback interface
    public interface ServiceConnectionListener {
        void onServiceConnected();
        void onServiceDisconnected();
        void onServiceFailed();
        void onDataReceived(String hexData);
    }

    // Set data listener
    public void setDataReceiveListener(ServiceConnectionListener dataListener) {
        this.listener = dataListener;
    }

    private ServiceConnectionListener  listener;

    public SPDaemonClient(Context context) {
        this.context = context.getApplicationContext();
    }
    
    // Service connection object
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            // Get AIDL interface instance
            ispManager = ISPManager.Stub.asInterface(service);
            isBound = true;
            
            if (listener != null) {
                listener.onServiceConnected();
            }

        }
        
        @Override
        public void onServiceDisconnected(ComponentName name) {
            ispManager = null;
            isBound = false;
            
            if (listener != null) {
                listener.onServiceDisconnected();
            }
            
            // Try to reconnect
            reconnect();
        }
    };
    
    /**
     * Bind the service
     */
    public void bindService(ServiceConnectionListener listener) {
        this.listener = listener;

        try {
            Intent intent = new Intent();
            // Set service package and class name
            intent.setClassName("com.dspread.serialport", 
                              "com.dspread.spdaemon.RemoteService");
            
            // Bind the service
            boolean result = context.bindService(intent, 
                serviceConnection, 
                Context.BIND_AUTO_CREATE);
            
            if (!result && listener != null) {
                listener.onServiceFailed();
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            if (listener != null) {
                listener.onServiceFailed();
            }
        }
    }
    
    /**
     * Unbind the service
     */
    public void unbindService() {
        if (isBound) {
            context.unbindService(serviceConnection);
            isBound = false;
            ispManager = null;
        }
    }
    

    /**
     * Reconnect
     */
    private void reconnect() {
        new Thread(() -> {
            try {
                Thread.sleep(3000); // Wait 3 seconds before retrying
                
                if (!isBound) {
                    bindService(listener);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }
    
    // ==================== Business methods ====================
    
    /**
     * Open serial port
     */
    public int openSerialPort() {
        if (!isBound || ispManager == null) {
            return -1;
        }


        try {
            return ispManager.start(3, "com.dspread.moduletestdemo", mReadListener);
        } catch (RemoteException e) {
            e.printStackTrace();
            return -1;
        }
    }
    
    /**
     * Close serial port
     */
    public boolean closeSerialPort(int fd) {
        if (!isBound || ispManager == null) {
            return false;
        }
        
        try {
            ispManager.finish(3,"com.dspread.moduletestdemo");
        } catch (RemoteException e) {
            throw new RuntimeException(e);

        }
        return true;
    }
    
    /**
     * Write data
     */
    public int writeData(byte[] b) {
        if (!isBound || ispManager == null) {
            return -1;
        }
        
        try {

            byte[] bytesData = new byte[b.length];
//            Arrays.fill(bytesData, (byte) 0xFF);
            System.arraycopy(b, 0, bytesData, 0, b.length);
            ispManager.write(bytesData, 0, bytesData.length);
            ispManager.flush();
        } catch (RemoteException e) {
            e.printStackTrace();

        }
        return 0;
    }




    private static final byte[] read_buf = new byte[2048];
    private volatile static int read_buf_len = 0;


    private ISPListener.Stub mReadListener = new ISPListener.Stub() {
        @Override
        public void status(int type) throws RemoteException {
               Log.w("type","mReadListener==type---"+type);
            }

        @Override
        public boolean isToUpdate() throws RemoteException {
            if (listener != null) {
                Log.w("type","mReadListener==type-3--");
            } else {
                Log.w("type","mReadListener==type-4--");
                return false;
            }
            return true;
        }

        @Override
        public void updateSpSuccess() throws RemoteException {
            Log.w("type","mReadListener==type-5--");
//            initService();
//            openUart();
        }

        @Override
        public void read(byte[] b) throws RemoteException {
            byte[] buffer = new byte[1024];
            Log.w("type","mReadListener==type--02-");
            String sBty = byteArray2Hex(b);
            if (sBty == null) {
                return;
            }
            if (!sBty.isEmpty()) {
                Log.w("type","mReadListener==type--2-");
            }
            int length = b.length;
            if (length > 0) {
                System.arraycopy(b, 0, buffer, 0, length);
                if (!(read_buf_len == 0 && buffer[0] == 0)) {
                    System.arraycopy(buffer, 0, read_buf, read_buf_len, length);
                    read_buf_len += length;
                        String realDatas = byteArray2Hex(read_buf, read_buf_len);
                    Log.d("str","str=="+realDatas);
                    listener.onDataReceived(realDatas);

                    }
                }

            }
        };
    public static String byteArray2Hex( byte [] raw , int len) {
        if ( raw == null ) {
            return null;
        }
        final StringBuilder hex = new StringBuilder( 2 * len );
        for (int i = 0; i < len; i++) {
            hex.append(HEXES.charAt((raw[i] & 0xF0) >> 4))
                    .append(HEXES.charAt((raw[i] & 0x0F)));
        }
        return hex.toString();
    }
    static final String HEXES = "0123456789ABCDEF";
    public static String byteArray2Hex( byte [] raw ) {
        if ( raw == null ) {
            return null;
        }
        final StringBuilder hex = new StringBuilder( 2 * raw.length );
        for ( final byte b : raw ) {
            hex.append(HEXES.charAt((b & 0xF0) >> 4))
                    .append(HEXES.charAt((b & 0x0F)));
        }
        return hex.toString();
    }

}