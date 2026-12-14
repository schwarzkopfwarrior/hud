package local.hudlight;
import android.bluetooth.*;
import android.content.Context;
import android.os.*;
import java.util.UUID;
import java.util.function.Consumer;

/** All GATT operations run serially on the main handler. An in-flight frame is never spliced. */
final class Link extends BluetoothGattCallback {
 final Handler h=new Handler(Looper.getMainLooper()); final Context ctx; final Consumer<String> status; final Runnable ready;
 final UUID svc=uuid(1), data=uuid(7); BluetoothGatt g; BluetoothGattCharacteristic ch;
 boolean closed,available,writing; int payload=19, step,pos,bright,pendingBright; byte[] active,pending;
 static UUID uuid(int n){return UUID.fromString("8a7e000"+n+"-4d6e-4c48-9a9d-484c504c0001");}
 Link(Context c,Consumer<String> s,Runnable r){ctx=c.getApplicationContext();status=s;ready=r;}
 void connect(String addr){try {BluetoothManager m=ctx.getSystemService(BluetoothManager.class);g=m.getAdapter().getRemoteDevice(addr).connectGatt(ctx,false,this,BluetoothDevice.TRANSPORT_LE);if(g==null){fail("Нет соединения");return;}deadline(15000);}catch(RuntimeException e){fail("Проверь Bluetooth и разрешения");}}
 final Runnable timeout=()->fail("HUD не отвечает. Нажми «Переподключить»");
 void deadline(long ms){h.removeCallbacks(timeout);h.postDelayed(timeout,ms);}
 void fail(String why){if(closed)return;close();status.accept(why);}
 void close(){closed=true;available=false;h.removeCallbacksAndMessages(null);active=pending=null;BluetoothGatt old=g;g=null;if(old!=null){try{old.disconnect();}catch(RuntimeException ignored){}try{old.close();}catch(RuntimeException ignored){}}}
 @Override public void onConnectionStateChange(BluetoothGatt obj,int st,int state){h.post(()->{if(closed||g!=obj)return;if(st!=0||state==BluetoothProfile.STATE_DISCONNECTED){fail("Связь потеряна. Нажми «Переподключить»");return;}if(state==BluetoothProfile.STATE_CONNECTED){try{deadline(12000);if(!g.discoverServices())fail("Не удалось получить сервисы");}catch(RuntimeException e){fail("Нет доступа к BLE");}}});}
 @Override public void onServicesDiscovered(BluetoothGatt obj,int st){h.post(()->{if(closed||g!=obj)return;BluetoothGattService s=g.getService(svc);ch=s==null?null:s.getCharacteristic(data);if(st!=0||ch==null||(ch.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)==0){fail("Выбранное устройство не поддерживает протокол HUD");return;}try{if(!g.requestMtu(247))start();else deadline(8000);}catch(RuntimeException e){fail("Ошибка настройки BLE");}});}
 @Override public void onMtuChanged(BluetoothGatt obj,int mtu,int st){h.post(()->{if(closed||g!=obj)return;if(st==0)payload=Math.max(1,Math.min(240,mtu-4));if(ch!=null&&!available)start();});}
 void start(){h.removeCallbacks(timeout);available=true;status.accept("Подключён");ready.run();}
 void display(byte[] frame,int brightness){if(closed||!available)return;pending=frame;pendingBright=brightness;if(!writing&&active==null)next();}
 void next(){if(closed||writing)return;if(active==null){if(pending==null)return;active=pending;pending=null;bright=pendingBright;pos=0;step=0;}
 byte[] packet;int n=active.length;
 if(step==0){packet=new byte[]{0x10,(byte)bright};step=1;}else if(step==1){packet=new byte[]{1,(byte)n,(byte)(n>>8),(byte)(n>>16),(byte)(n>>24)};step=2;}else if(pos<n){int k=Math.min(payload,n-pos);packet=new byte[k+1];packet[0]=2;System.arraycopy(active,pos,packet,1,k);pos+=k;}else{packet=new byte[]{3};active=null;}
 writing=true;try{boolean ok;if(Build.VERSION.SDK_INT>=33){ok=g.writeCharacteristic(ch,packet,BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)==0;}else{ch.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);ch.setValue(packet);ok=g.writeCharacteristic(ch);}if(!ok)fail("HUD занят. Переподключись");else deadline(3500);}catch(RuntimeException e){fail("Ошибка записи BLE");}}
 @Override public void onCharacteristicWrite(BluetoothGatt obj,BluetoothGattCharacteristic c,int st){h.post(()->{if(closed||obj!=g||!writing||!data.equals(c.getUuid()))return;h.removeCallbacks(timeout);writing=false;if(st!=0){fail("Ошибка передачи: "+st);return;}h.postDelayed(this::next,3);});}
}
