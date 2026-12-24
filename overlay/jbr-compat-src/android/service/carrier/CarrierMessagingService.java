/*
 * Copyright (C) 2014 The Android Open Source Project. Licensed under the Apache License, Version 2.0.
 * jbr [compat API 21]: the app-side class; telephony on this ROM never binds it (no carrier privileges).
 */
package android.service.carrier;
import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.IBinder;
import android.os.RemoteException;
import java.util.List;
/** @hide */
public abstract class CarrierMessagingService extends Service {
    public static final String SERVICE_INTERFACE
            = "android.service.carrier.CarrierMessagingService";
    public static final int RECEIVE_OPTIONS_DEFAULT = 0;
    public static final int RECEIVE_OPTIONS_DROP = 0x1;
    public static final int RECEIVE_OPTIONS_SKIP_NOTIFY_WHEN_CREDENTIAL_PROTECTED_STORAGE_UNAVAILABLE = 0x2;
    public static final int SEND_STATUS_OK = 0;
    public static final int SEND_STATUS_RETRY_ON_CARRIER_NETWORK = 1;
    public static final int SEND_STATUS_ERROR = 2;
    public static final int DOWNLOAD_STATUS_OK = 0;
    public static final int DOWNLOAD_STATUS_RETRY_ON_CARRIER_NETWORK = 1;
    public static final int DOWNLOAD_STATUS_ERROR = 2;
    public static final int SEND_FLAG_REQUEST_DELIVERY_STATUS = 1;
    public void onFilterSms(MessagePdu pdu, String format, int destPort,
            int subId, ResultCallback<Boolean> callback) {
        // optional
        try {
            callback.onReceiveResult(true);
        } catch (RemoteException ex) {
        }
    }
    public void onReceiveTextSms(MessagePdu pdu, String format,
            int destPort, int subId, final ResultCallback<Integer> callback) {
        onFilterSms(pdu, format, destPort, subId, new ResultCallback<Boolean>() {
            public void onReceiveResult(Boolean result) throws RemoteException {
                callback.onReceiveResult(result ? RECEIVE_OPTIONS_DEFAULT : RECEIVE_OPTIONS_DROP
                    | RECEIVE_OPTIONS_SKIP_NOTIFY_WHEN_CREDENTIAL_PROTECTED_STORAGE_UNAVAILABLE);
            }
        });
    }
    public void onSendTextSms(
            String text, int subId, String destAddress,
            ResultCallback<SendSmsResult> callback) {
        // optional
        try {
            callback.onReceiveResult(new SendSmsResult(SEND_STATUS_RETRY_ON_CARRIER_NETWORK, 0));
        } catch (RemoteException ex) {
        }
    }
    public void onSendTextSms(
            String text, int subId, String destAddress,
            int sendSmsFlag, ResultCallback<SendSmsResult> callback) {
        // optional
        onSendTextSms(text, subId, destAddress, callback);
    }
    public void onSendDataSms(byte[] data, int subId,
            String destAddress, int destPort,
            ResultCallback<SendSmsResult> callback) {
        // optional
        try {
            callback.onReceiveResult(new SendSmsResult(SEND_STATUS_RETRY_ON_CARRIER_NETWORK, 0));
        } catch (RemoteException ex) {
        }
    }
    public void onSendDataSms(byte[] data, int subId,
            String destAddress, int destPort, int sendSmsFlag,
            ResultCallback<SendSmsResult> callback) {
        // optional
        onSendDataSms(data, subId, destAddress, destPort, callback);
    }
    public void onSendMultipartTextSms(List<String> parts,
            int subId, String destAddress,
            ResultCallback<SendMultipartSmsResult> callback) {
        // optional
        try {
            callback.onReceiveResult(
                    new SendMultipartSmsResult(SEND_STATUS_RETRY_ON_CARRIER_NETWORK, null));
        } catch (RemoteException ex) {
        }
    }
    public void onSendMultipartTextSms(List<String> parts,
            int subId, String destAddress, int sendSmsFlag,
            ResultCallback<SendMultipartSmsResult> callback) {
        // optional
        onSendMultipartTextSms(parts, subId, destAddress, callback);
    }
    public void onSendMms(Uri pduUri, int subId,
            Uri location, ResultCallback<SendMmsResult> callback) {
        // optional
        try {
            callback.onReceiveResult(new SendMmsResult(SEND_STATUS_RETRY_ON_CARRIER_NETWORK, null));
        } catch (RemoteException ex) {
        }
    }
    public void onDownloadMms(Uri contentUri, int subId, Uri location,
            ResultCallback<Integer> callback) {
        // optional
        try {
            callback.onReceiveResult(DOWNLOAD_STATUS_RETRY_ON_CARRIER_NETWORK);
        } catch (RemoteException ex) {
        }
    }
    // nothing on this ROM binds a carrier messaging app, so there is no binder to hand out
    public IBinder onBind(Intent intent) { return null; }
    public static final class SendMmsResult {
        private int mSendStatus;
        private byte[] mSendConfPdu;
        public SendMmsResult(int sendStatus, byte[] sendConfPdu) {
            mSendStatus = sendStatus;
            mSendConfPdu = sendConfPdu;
        }
        public int getSendStatus() {
            return mSendStatus;
        }
        public byte[] getSendConfPdu() {
            return mSendConfPdu;
        }
    }
    public static final class SendSmsResult {
        private final int mSendStatus;
        private final int mMessageRef;
        public SendSmsResult(int sendStatus, int messageRef) {
            mSendStatus = sendStatus;
            mMessageRef = messageRef;
        }
        public int getMessageRef() {
            return mMessageRef;
        }
        public int getSendStatus() {
            return mSendStatus;
        }
    }
    public static final class SendMultipartSmsResult {
        private final int mSendStatus;
        private final int[] mMessageRefs;
        public SendMultipartSmsResult(int sendStatus, int[] messageRefs) {
            mSendStatus = sendStatus;
            mMessageRefs = messageRefs;
        }
        public int[] getMessageRefs() {
            return mMessageRefs;
        }
        public int getSendStatus() {
            return mSendStatus;
        }
    }
    public interface ResultCallback<T> {
        public void onReceiveResult(T result) throws RemoteException;
    }
}
