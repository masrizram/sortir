package id.masrizram.sortir;
import android.app.Dialog;
import android.view.*;
import android.widget.*;
import android.text.*;
import static id.masrizram.sortir.Rules.*;

final class Simulation {
 static void show(Main a){
  Profile p=DriverForm.load(a);
  Dialog sheet=new Dialog(a);sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);
  ScrollView scroll=new ScrollView(a);LinearLayout body=new LinearLayout(a);body.setOrientation(1);
  int pad=a.dp(20);body.setPadding(pad,pad,pad,a.dp(40));body.setBackground(a.shape(Main.panel,Main.radius));scroll.addView(body);
  LinearLayout header=a.strip(body);TextView title=a.cell(header,"Simulasi tarif",21,Main.white);title.setGravity(Gravity.CENTER_VERTICAL);
  TextView close=new TextView(a);close.setText("Tutup");close.setTextColor(Main.mint);close.setMinHeight(a.dp(48));close.setMinWidth(a.dp(58));close.setGravity(Gravity.CENTER);header.addView(close);close.setOnClickListener(v->sheet.dismiss());
  a.caption(body,p.car+"  ·  "+rp(p.cost)+"/km  ·  Tidak masuk rekap",13,Main.muted);
  Spinner apps=new Spinner(a);apps.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,names));body.addView(apps,-1,a.dp(52));
  EditText[] fields=new EditText[3];
  for(int i=0;i<3;i++){
   String label=new String[]{"Tarif","Jemput","Antar"}[i];LinearLayout row=a.strip(body);row.setPadding(a.dp(10),0,a.dp(10),0);row.setBackground(a.shape(Main.raised,14));((LinearLayout.LayoutParams)row.getLayoutParams()).bottomMargin=a.dp(8);
   TextView key=a.cell(row,label,15,Main.white);key.setGravity(Gravity.CENTER_VERTICAL);
   if(i==0)a.cell(row,"Rp",14,Main.mint).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
   EditText input=fields[i]=new EditText(a);input.setInputType(8194);input.setSingleLine(true);input.setContentDescription(label);input.setHint(i==0?"100000":"0,0");input.setTextColor(Main.white);input.setFontFeatureSettings("'tnum' 1");input.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);row.addView(input,new LinearLayout.LayoutParams(0,-2,1.5f));
   if(i!=0)a.cell(row," km",14,Main.muted).setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
  }
  LinearLayout result=a.card(body,Main.raised);TextView status=a.caption(result,"",16,Main.mint),net=a.caption(result,"",22,Main.white),note=a.caption(result,"",14,Main.muted);
  Runnable update=()->{
   net.setText("");note.setText("");status.setTextColor(Main.muted);status.setText("Isi tarif dan kedua jarak");
   for(EditText e:fields)if(e.length()==0)return;
   try{
    int f=Profile.money(fields[0].getText().toString(),1);String pick=fields[1].getText().toString();double x=pick.equals("0")?0:Profile.km(pick),y=Profile.km(fields[2].getText().toString());
    String answer=judge(apps.getSelectedItemPosition(),f,x,y,p);boolean take=answer.startsWith("AMBIL");
    status.setTextColor(take?Main.mint:answer.startsWith("CEK")?Main.gold:Main.coral);status.setText(take?"AMBIL • Layak":answer);
    net.setText("Est. bersih  "+rp(Math.round(f*.92-(x+y)*p.cost)));
    note.setText("Total "+km(x+y)+" km  ·  Komisi 8%"+(take?"\n"+answer.substring(answer.lastIndexOf('•')+1).trim():""));
   }catch(IllegalArgumentException e){status.setTextColor(Main.gold);status.setText("Periksa tarif dan jarak. Contoh: 100000 dan 3,5 km.");}
  };
  for(EditText e:fields)e.addTextChangedListener(new TextWatcher(){public void afterTextChanged(Editable t){update.run();}public void beforeTextChanged(CharSequence t,int i,int j,int k){}public void onTextChanged(CharSequence t,int i,int j,int k){}});
  apps.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> v,View w,int i,long l){update.run();}public void onNothingSelected(AdapterView<?> v){}});
  update.run();sheet.setContentView(scroll);Window win=sheet.getWindow();win.setBackgroundDrawableResource(android.R.color.transparent);win.setGravity(Gravity.BOTTOM);win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);sheet.show();win.setLayout(-1,-2);
 }
}
