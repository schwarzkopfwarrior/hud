package local.hudlight;
import android.graphics.*;
import android.text.*;
import java.io.ByteArrayOutputStream;

final class Card {
 static byte[] draw(int h, boolean rotateLeft, boolean alert, String appName, String text){
  // Keep the physical frame dimensions unchanged: the HUD firmware expects
  // a 240 x h JPEG. Rotate the drawing canvas, not the encoded bitmap.
  final int frameWidth=240;
  final int frameHeight=h;
  final int layoutWidth=rotateLeft?h:frameWidth;
  final int layoutHeight=rotateLeft?frameWidth:frameHeight;

  Bitmap b=Bitmap.createBitmap(frameWidth,frameHeight,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(b);
  c.drawColor(alert ? Color.WHITE : Color.BLACK);
  if(rotateLeft){
   c.translate(frameWidth/2f,frameHeight/2f);
   c.rotate(-90f);
   c.translate(-layoutWidth/2f,-layoutHeight/2f);
  }

  final int centerX=layoutWidth/2;
     final int inset=12;
     if(alert){
     final boolean hasText=text!=null&&!text.trim().isEmpty();
     final int iconWidth=28, iconHeight=18;
     final int iconY=hasText?29:layoutHeight/2-19;
     drawEnvelope(c,centerX,iconY,iconWidth,iconHeight,Color.BLACK,2);
    
     TextPaint title=new TextPaint(Paint.ANTI_ALIAS_FLAG);
     title.setColor(Color.BLACK);
     title.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
     title.setTextSize(24);
     title.setTextAlign(Paint.Align.CENTER);
     String label=TextUtils.isEmpty(appName)?"Уведомление":appName.replace('\n',' ').replace('\r',' ');
     CharSequence fit=TextUtils.ellipsize(label,title,layoutWidth-2*inset,TextUtils.TruncateAt.END);
     int titleBaseline=iconY+37;
     c.drawText(fit.toString(),centerX,titleBaseline,title);
    
     if(hasText){
     TextPaint body=new TextPaint(Paint.ANTI_ALIAS_FLAG);
     body.setColor(Color.BLACK);
     body.setTextSize(21);
     int top=titleBaseline+13;
     int lineHeight=(int)Math.ceil(body.getFontMetrics().descent-body.getFontMetrics().ascent);
     StaticLayout lines=StaticLayout.Builder.obtain(text,0,text.length(),body,layoutWidth-2*inset)
     .setAlignment(Layout.Alignment.ALIGN_CENTER)
     .setIncludePad(false)
     .setMaxLines(Math.max(1,(layoutHeight-top-inset)/lineHeight))
     .setEllipsize(TextUtils.TruncateAt.END)
     .build();
     c.save();
     c.clipRect(inset,top,layoutWidth-inset,layoutHeight-inset);
     c.translate(inset,top);
     lines.draw(c);
     c.restore();
     }
     }else{
     drawEnvelope(c,centerX,layoutHeight/2,28,18,0xff468295,2);
     }
     ByteArrayOutputStream out=new ByteArrayOutputStream();
  b.compress(Bitmap.CompressFormat.JPEG,76,out);
  b.recycle();
  return out.toByteArray();
 }

     private static void drawEnvelope(Canvas c,int x,int y,int w,int h,int color,int stroke){
     Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
     p.setColor(color);
     p.setStyle(Paint.Style.STROKE);
     p.setStrokeWidth(stroke);
     float left=x-w/2f, right=x+w/2f, top=y-h/2f, bottom=y+h/2f;
     c.drawRoundRect(left,top,right,bottom,3,3,p);
     c.drawLine(left+2,top+3,x,y+2,p);
     c.drawLine(x,y+2,right-2,top+3,p);
     }
    }
    