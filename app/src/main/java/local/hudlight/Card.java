package local.hudlight;
import android.graphics.*;
import android.text.*;
import java.io.ByteArrayOutputStream;

final class Card {
 static byte[] draw(int h, boolean rotateLeft, boolean alert, String text){
  // Keep the physical frame dimensions unchanged: the HUD firmware expects
  // a 240 x h JPEG. Rotate the drawing canvas, not the encoded bitmap.
  final int frameWidth=240;
  final int frameHeight=h;
  final int layoutWidth=rotateLeft?h:frameWidth;
  final int layoutHeight=rotateLeft?frameWidth:frameHeight;

  Bitmap b=Bitmap.createBitmap(frameWidth,frameHeight,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(b);
  c.drawColor(0xff000000);
  if(rotateLeft){
   c.translate(frameWidth/2f,frameHeight/2f);
   c.rotate(-90f);
   c.translate(-layoutWidth/2f,-layoutHeight/2f);
  }

  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  p.setColor(alert?0xff65d8ff:0xff468295);
  p.setStyle(Paint.Style.STROKE);
  p.setStrokeWidth(alert?5:3);
  int centerX=layoutWidth/2;
  int y=alert?layoutHeight/3:layoutHeight/2;
  c.drawRoundRect(centerX-36,y-23,centerX+36,y+23,7,7,p);
  c.drawLine(centerX-34,y-20,centerX,y+4,p);
  c.drawLine(centerX,y+4,centerX+34,y-20,p);

  if(alert){
   p.setStyle(Paint.Style.FILL);
   p.setTextAlign(Paint.Align.CENTER);
   p.setTextSize(23);
   c.drawText("Mattermost",centerX,y+57,p);
   if(text!=null&&!text.isEmpty()){
    TextPaint t=new TextPaint(Paint.ANTI_ALIAS_FLAG);
    t.setColor(Color.WHITE);
    t.setTextSize(19);
    int top=y+70;
    StaticLayout l=StaticLayout.Builder.obtain(text,0,text.length(),t,layoutWidth-20)
      .setAlignment(Layout.Alignment.ALIGN_CENTER)
      .setIncludePad(false)
      .setMaxLines(Math.max(1,(layoutHeight-top-6)/24))
      .setEllipsize(TextUtils.TruncateAt.END)
      .build();
    c.save();
    c.translate(10,top);
    l.draw(c);
    c.restore();
   }
  }
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  b.compress(Bitmap.CompressFormat.JPEG,76,out);
  b.recycle();
  return out.toByteArray();
 }
}
