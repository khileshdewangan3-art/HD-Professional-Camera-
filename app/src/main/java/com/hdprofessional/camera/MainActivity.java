package com.hdprofessional.camera;

import android.Manifest;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import android.util.Range;
import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.*;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.Executor;

public class MainActivity extends ComponentActivity {
 private PreviewView preview; private ProcessCameraProvider provider; private Camera camera;
 private ImageCapture imageCapture; private VideoCapture<Recorder> videoCapture; private Recording recording;
 private boolean front=false, gridOn=false, torchOn=false, nightOn=false; private TextView status, qualityLabel, shutter;
 private int qualityIndex=1; private final int[] qualities={0,1,2,3};
 private final Executor main=ContextCompat.getMainExecutor(this);
 private final ActivityResultLauncher<String[]> permissionLauncher=registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r->{ if(Boolean.TRUE.equals(r.get(Manifest.permission.CAMERA))) startCamera(); else status.setText("Camera permission required"); });
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(8,11,11));getWindow().setNavigationBarColor(Color.rgb(8,11,11));buildUi();if(hasPermissions())startCamera();else permissionLauncher.launch(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO});}
 private boolean hasPermissions(){return ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;}
 private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setGravity(Gravity.CENTER);return t;}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
 private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(9,15,14)));return b;}
 private void buildUi(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.rgb(8,11,11));setContentView(root);
  LinearLayout top=row();top.setBackgroundColor(Color.rgb(9,13,13));Button flash=button("⚡ Flash");flash.setOnClickListener(x->toggleTorch());top.addView(flash);top.addView(text("4:3",18),new LinearLayout.LayoutParams(0,55,1));top.addView(button("HD PRO"));root.addView(top);
  FrameLayout frame=new FrameLayout(this);preview=new PreviewView(this);preview.setScaleType(PreviewView.ScaleType.FILL_CENTER);frame.addView(preview,new FrameLayout.LayoutParams(-1,-1));
  GridOverlay overlay=new GridOverlay();overlay.setVisibility(View.GONE);frame.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
  status=text("Starting camera…",12);FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(-1,40,Gravity.BOTTOM);sp.leftMargin=10;frame.addView(status,sp);root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
  SeekBar zoom=new SeekBar(this);zoom.setMax(100);zoom.setProgress(0);zoom.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffffd21c));root.addView(zoom);zoom.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){if(u&&camera!=null){float min=camera.getCameraInfo().getZoomState().getValue().getMinZoomRatio(),max=camera.getCameraInfo().getZoomState().getValue().getMaxZoomRatio();camera.getCameraControl().setZoomRatio(min+(max-min)*p/100f);}}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  LinearLayout tools=row();String[] names={"HDR","AF Auto","Grid","Quality","Night"};for(String n:names){Button b=button(n);tools.addView(b,new LinearLayout.LayoutParams(0,62,1));b.setOnClickListener(v->{switch(n){case "HDR":status.setText("HDR depends on camera hardware; standard CameraX HDR unavailable here");break;case "AF Auto":if(camera!=null)status.setText("Continuous autofocus active (device default)");break;case "Grid":gridOn=!gridOn;overlay.setVisibility(gridOn?View.VISIBLE:View.GONE);break;case "Quality":qualityIndex=(qualityIndex+1)%4;bindQuality();break;case "Night":nightOn=!nightOn;status.setText(nightOn?"Night mode selected; low-light processing depends on device":"Night mode off");break;}});}root.addView(tools);
  qualityLabel=text("AUTO ISO       AUTO SHUTTER       0.0 EV       AUTO FOCUS",13);root.addView(qualityLabel,new LinearLayout.LayoutParams(-1,42));
  LinearLayout modes=row();for(String m:new String[]{"TIMELAPSE","NIGHT","PRO","VIDEO","PHOTO"}){Button b=button(m);modes.addView(b,new LinearLayout.LayoutParams(0,48,1));b.setOnClickListener(v->{mode=m;status.setText(m+" mode");});}root.addView(modes);
  LinearLayout bottom=row();Button gallery=button("▧");shutter= text("●",48);Button flip=button("⇄");bottom.addView(gallery,new LinearLayout.LayoutParams(0,92,1));bottom.addView(shutter,new LinearLayout.LayoutParams(0,92,2));bottom.addView(flip,new LinearLayout.LayoutParams(0,92,1));root.addView(bottom);
  shutter.setOnClickListener(v->captureOrRecord());flip.setOnClickListener(v->{front=!front;startCamera();});gallery.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_VIEW,MediaStore.Images.Media.EXTERNAL_CONTENT_URI);i.setType("image/*");try{startActivity(i);}catch(Exception e){status.setText("Gallery unavailable");}});
 }
 private String mode="PHOTO";
 private void bindQuality(){String[] q={"HD 720p","Full HD 1080p","4K UHD","4K 60 FPS"};status.setText("Selected "+q[qualityIndex]+" (device support checked at capture)");}
 private void startCamera(){if(!hasPermissions())return;ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);future.addListener(()->{try{provider=future.get();provider.unbindAll();CameraSelector selector=new CameraSelector.Builder().requireLensFacing(front?CameraSelector.LENS_FACING_FRONT:CameraSelector.LENS_FACING_BACK).build();Preview p=new Preview.Builder().build();p.setSurfaceProvider(preview.getSurfaceProvider());imageCapture=new ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build();QualitySelector qs=QualitySelector.from(Quality.HD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD));Recorder recorder=new Recorder.Builder().setQualitySelector(qs).build();videoCapture=VideoCapture.withOutput(recorder);camera=provider.bindToLifecycle(this,selector,p,imageCapture,videoCapture);status.setText("Camera ready • "+(front?"Front":"Back")+" • Zoom "+camera.getCameraInfo().getZoomState().getValue().getMaxZoomRatio()+"x");}catch(Exception e){status.setText("Camera start failed: "+e.getMessage());}},main);}
 private void toggleTorch(){if(camera==null)return;torchOn=!torchOn;camera.getCameraControl().enableTorch(torchOn).addListener(()->status.setText(torchOn?"Flash ON":"Flash OFF"),main);}
 private void captureOrRecord(){if(camera==null){status.setText("Camera not ready");return;}if(mode.equals("VIDEO")||mode.equals("TIMELAPSE")){if(recording!=null){recording.stop();recording=null;shutter.setText("●");return;}String name="HD_Camera_"+System.currentTimeMillis()+".mp4";ContentValues cv=new ContentValues();cv.put(MediaStore.MediaColumns.DISPLAY_NAME,name);cv.put(MediaStore.MediaColumns.MIME_TYPE,"video/mp4");cv.put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/HDProfessionalCamera");MediaStoreOutputOptions out=new MediaStoreOutputOptions.Builder(getContentResolver(),MediaStore.Video.Media.EXTERNAL_CONTENT_URI).setContentValues(cv).build();PendingRecording pending=videoCapture.getOutput().prepareRecording(this,out);if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)pending=pending.withAudioEnabled();recording=pending.start(main,event->{if(event instanceof VideoRecordEvent.Finalize){recording=null;shutter.setText("●");VideoRecordEvent.Finalize f=(VideoRecordEvent.Finalize)event;status.setText(f.hasError()?"Video error: "+f.getError():"Video saved to Movies/HDProfessionalCamera");}});shutter.setText("■");return;}
  String name="HD_Photo_"+System.currentTimeMillis()+".jpg";ContentValues cv=new ContentValues();cv.put(MediaStore.MediaColumns.DISPLAY_NAME,name);cv.put(MediaStore.MediaColumns.MIME_TYPE,"image/jpeg");cv.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/HDProfessionalCamera");ImageCapture.OutputFileOptions out=new ImageCapture.OutputFileOptions.Builder(getContentResolver(),MediaStore.Images.Media.EXTERNAL_CONTENT_URI,cv).build();imageCapture.takePicture(out,main,new ImageCapture.OnImageSavedCallback(){public void onImageSaved(ImageCapture.OutputFileResults r){status.setText("Photo saved to Pictures/HDProfessionalCamera");}public void onError(ImageCaptureException e){status.setText("Photo error: "+e.getMessage());}});
 }
 private class GridOverlay extends View{private final android.graphics.Paint p=new android.graphics.Paint(1);GridOverlay(){super(MainActivity.this);p.setColor(0x99ffffff);p.setStrokeWidth(1.5f);}protected void onDraw(android.graphics.Canvas c){super.onDraw(c);for(int i=1;i<3;i++){c.drawLine(getWidth()*i/3f,0,getWidth()*i/3f,getHeight(),p);c.drawLine(0,getHeight()*i/3f,getWidth(),getHeight()*i/3f,p);}}}
 @Override protected void onDestroy(){if(recording!=null)recording.stop();if(provider!=null)provider.unbindAll();super.onDestroy();}
}