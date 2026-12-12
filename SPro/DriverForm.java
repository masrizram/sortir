package id.masrizram.sortir;
import android.app.*;
import android.widget.*;
import android.content.*;
class DriverForm {
 static Profile load(Context c){return new Profile(c.getSharedPreferences("ui",0).getString("driver",Profile.DEFAULT));}
 static void show(Main a,boolean manual){
  if(!manual&&Main.live){a.toast("Hentikan sesi sebelum mengubah aturan");return;}
  Profile p=load(a);
  String[] labels=manual?new String[]{"Tarif (Rp)","Jemput (km)","Antar (km)"}:new String[]{"Jenis / nama mobil","Biaya jalan (Rp/km)","Lalamove • tarif minimal (Rp)","Lalamove • jemput maksimal (km)","Grab, Gojek, Maxim • tarif minimal (Rp)","Grab, Gojek, Maxim • jemput maksimal (km)","Bebas batas jemput penumpang mulai (Rp), 0 = nonaktif"};
  ScrollView scroll=new ScrollView(a);LinearLayout col=new LinearLayout(a);col.setOrientation(1);int pad=a.dp(20);col.setPadding(pad,pad,pad,pad);scroll.addView(col);
  Spinner platform=new Spinner(a);if(manual){platform.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,Rules.names));col.addView(platform);}
  EditText[] inputs=new EditText[labels.length];
  for(int i=0;i<labels.length;i++){
   a.caption(col,labels[i],14,Main.muted);EditText e=inputs[i]=new com.google.android.material.textfield.TextInputEditText(a);e.setSingleLine(true);e.setFontFeatureSettings("tnum");
   if(manual||i>0)e.setInputType(8194);if(!manual)e.setText(p.fields[i]);col.addView(e,-1,-2);
  }
  androidx.appcompat.app.AlertDialog d=new com.google.android.material.dialog.MaterialAlertDialogBuilder(a).setTitle(manual?"Simulasi • tanpa mengubah rekap":"Mobil & batas order").setView(scroll).setPositiveButton(manual?"Hitung":"Simpan",null).setNegativeButton("Tutup",null).create();d.show();
  d.getButton(-1).setOnClickListener(v->{try{
   String[] values=new String[inputs.length];for(int i=0;i<values.length;i++)values[i]=inputs[i].getText().toString().trim();
   if(manual){int f=Profile.money(values[0],1);double x=values[1].equals("0")?0:Profile.km(values[1]),y=Profile.km(values[2]);new AlertDialog.Builder(a).setTitle("Total "+Rules.km(x+y)+" km").setMessage(Rules.judge(platform.getSelectedItemPosition(),f,x,y,p)).setPositiveButton("Kembali",null).show();return;}
   String encoded=String.join("|",values);new Profile(encoded);if(Main.live)return;
   a.getSharedPreferences("ui",0).edit().putString("driver",encoded).apply();d.dismiss();a.toast("Profil disimpan");a.recreate();
  }catch(IllegalArgumentException ex){a.toast("Isi semua kolom. Gunakan angka rupiah dan jarak 0,01–500 km. Pengecualian harus 0 atau minimal sebesar tarif penumpang.");}});
 }
}
