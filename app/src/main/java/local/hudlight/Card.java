package local.hudlight;
import android.graphics.*;
import android.text.*;
import java.io.ByteArrayOutputStream;
final class Card {
 static byte[] draw(int h, boolean rotateLeft, boolean alert,String text){
 Bitmap b=Bitmap.createBitmap(240,h,Bitmap.Config.ARGB_8888); Canvas c=new Canvas(b); c.drawColor(0xff000000);
 Paint p=new Paint(1); p.setColor(alert?0xff65d8ff:0xff468295); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(alert?5:3);
 int y=alert?h/3:h/2; c.drawRoundRect(84,y-23,156,y+23,7,7,p); c.drawLine(86,y-20,120,y+4,p);c.drawLine(120,y+4,154,y-20,p);
 if(alert){p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(23);c.drawText("Mattermost",120,y+57,p);
 if(text!=null&&!text.isEmpty()){TextPaint t=new TextPaint(1);t.setColor(-1);t.setTextSize(19); int top=y+70; StaticLayout l=StaticLayout.Builder.obtain(text,0,text.length(),t,220).setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).setMaxLines(Math.max(1,(h-top-6)/24)).setEllipsize(TextUtils.TruncateAt.END).build();c.translate(10,top);l.draw(c);} }
 if(rotateLeft){Matrix matrix=new Matrix();matrix.setRotate(-90f);Bitmap rotated=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),matrix,true);b.recycle();b=rotated;}ByteArrayOutputStream out=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.JPEG,76,out);b.recycle();return out.toByteArray(); }
}
