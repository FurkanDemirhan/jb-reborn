package android.content;

// jbr [AC221]: Java 8 version of the framework interface (the API 26/28 callbacks are default methods); replaces framework.jar's.
public interface ServiceConnection {
    void onServiceConnected(ComponentName name, android.os.IBinder service);
    void onServiceDisconnected(ComponentName name);
    default void onBindingDied(ComponentName name) { }
    default void onNullBinding(ComponentName name) { }
}
