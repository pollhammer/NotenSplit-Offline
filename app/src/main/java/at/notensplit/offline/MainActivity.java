package at.notensplit.offline;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.pdf.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final int PICK_PDF=10, PICK_FOLDER=11;
    private static final int INK=0xff203044;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private File root, project;
    private String title="";
    private int pageIndex=0, pageCount=0;
    private final TreeMap<Integer,PageData> pages=new TreeMap<>();
    private Bitmap preview;
    private LinearLayout editor;
    private TextView status, pageLabel, hint;
    private ScoreView score;
    private Button previous, next;
    private boolean addMode=false, busy=false;
    private int selected=-1;
    private float zoom=1f;
    private ScrollView scroll;
    private HorizontalScrollView horizontal;
    private ProgressDialog activeProgress;
    private boolean vectorMode=true;
    private int progressBase=0, progressTotal=1;
    private TextView progressLabel;
    private boolean pairMode=false;

    private static class PageData {
        final ArrayList<Float> cuts=new ArrayList<>();
        final ArrayList<String> names=new ArrayList<>();
        boolean initialized=false;
        PageData(){names.add("");}
        float top(int i){return i==0?0:cuts.get(i-1);}
        float bottom(int i){return i==cuts.size()?1:cuts.get(i);}
        int segment(float y){int i=0;while(i<cuts.size() && y>=cuts.get(i))i++;return i;}
        void insert(float y){int i=segment(y);if(y-top(i)<.008f || bottom(i)-y<.008f)return;cuts.add(i,y);names.add(i+1,"");}
        void remove(int i){if(i>=0 && i<cuts.size()){cuts.remove(i);String right=names.remove(i+1);if(names.get(i).isEmpty())names.set(i,right);}}
        void reset(List<Float> list){cuts.clear();cuts.addAll(list);names.clear();for(int i=0;i<=cuts.size();i++)names.add("");initialized=true;}
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);root=new File(getFilesDir(),"projects");root.mkdirs();com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(getApplicationContext());vectorMode=getPreferences(0).getBoolean("vector",true);pairMode=getPreferences(0).getBoolean("pairs",false);buildUI();String last=getPreferences(0).getString("last","");if(!last.isEmpty()){File dir=new File(root,last);if(dir.isDirectory())try{openProject(dir);}catch(Exception e){error(e);}}}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
    private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(INK);return t;}
    private Button button(LinearLayout parent,String name,Runnable action){Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setTextSize(12);b.setMinHeight(dp(38));b.setMinimumHeight(dp(38));b.setPadding(dp(3),0,dp(3),0);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffe0ece9));b.setOnClickListener(v->{if(!busy)action.run();});parent.addView(b,new LinearLayout.LayoutParams(0,-2,1));return b;}
    private void buildUI(){
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(dp(8),dp(5),dp(8),dp(5));layout.setBackgroundColor(0xfff2f5f5);setContentView(layout);
        TextView heading=text("NotenSplit Offline · 0.2.1",20);heading.setTypeface(null,Typeface.BOLD);layout.addView(heading);
        TextView credit=text("APK by Manuel Pollhammer 2026",12);credit.setTextColor(0xff176c65);credit.setPaintFlags(credit.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG);credit.setPadding(0,dp(2),0,dp(4));credit.setContentDescription("APK by Manuel Pollhammer 2026 – Homepage im Browser öffnen");credit.setOnClickListener(v->openExternal("https://www.pollhammer.org"));layout.addView(credit);
        status=text("Partitur öffnen · Alles bleibt auf dem Gerät",12);status.setSingleLine(true);status.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);layout.addView(status);
        LinearLayout top=row();layout.addView(top);button(top,"PDF öffnen",this::pickPdf);button(top,"Projekte",this::showProjects);button(top,"Menü",this::menu);
        editor=new LinearLayout(this);editor.setOrientation(1);layout.addView(editor,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav=row();editor.addView(nav);previous=button(nav,"‹ Seite",()->go(pageIndex-1));pageLabel=text("",14);pageLabel.setGravity(Gravity.CENTER);nav.addView(pageLabel,new LinearLayout.LayoutParams(0,-2,1));pageLabel.setOnClickListener(v->jump());next=button(nav,"Seite ›",()->go(pageIndex+1));button(nav,"− Zoom",()->setZoom(zoom/1.3f));button(nav,"+ Zoom",()->setZoom(zoom*1.3f));
        LinearLayout bar=row();editor.addView(bar);button(bar,"Erkennen",()->new AlertDialog.Builder(this).setTitle("Diese Seite neu erkennen?").setMessage("Vorhandene Trennlinien und Namen dieser Seite werden ersetzt.").setNegativeButton("Abbrechen",null).setPositiveButton("Erkennen",(d,w)->{PageData p=current();p.reset(detect(preview));selected=-1;changed();}).show());button(bar,"+ Linie",()->{addMode=!addMode;refreshHint();});button(bar,"− Linie",this::removeLine);
        LinearLayout namesBar=row();editor.addView(namesBar);button(namesBar,"Stimmenfolge",this::nameSequence);button(namesBar,"Stimme",this::rename);button(namesBar,"Leeren",()->new AlertDialog.Builder(this).setMessage("Alle Trennlinien und Namen dieser Seite löschen?").setNegativeButton("Nein",null).setPositiveButton("Ja",(d,w)->{current().reset(Collections.emptyList());selected=0;changed();}).show());
        hint=text("",12);editor.addView(hint);refreshHint();
        scroll=new ScrollView(this);scroll.setFillViewport(false);editor.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));horizontal=new HorizontalScrollView(this);horizontal.setFillViewport(true);scroll.addView(horizontal,new ScrollView.LayoutParams(-1,-2));score=new ScoreView();horizontal.addView(score,new HorizontalScrollView.LayoutParams(-2,-2));horizontal.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)score.requestLayout();});progressLabel=text("",12);editor.addView(progressLabel);
        LinearLayout foot=row();editor.addView(foot);button(foot,"Vorschau",this::choosePreview);button(foot,"PDF exportieren",this::pickFolder);
        editor.setVisibility(View.GONE);
    }
    private void refreshHint(){hint.setText(addMode?"Tippe auf die gewünschte neue Trennlinie.":"Abschnitt antippen · Linie ziehen · zweimal tippen zum Benennen");}
    private void help(){new AlertDialog.Builder(this).setTitle("So funktioniert NotenSplit").setMessage("1. Partitur als PDF öffnen. Notensysteme werden näherungsweise erkannt.\n\n2. Trennlinien durch Ziehen verschieben, mit + ergänzen oder mit − entfernen. Abschnitt antippen und benennen. Unter Stimmenfolge lassen sich wiederkehrende Instrumente automatisch zuweisen.\n\n3. Titel oder gemeinsame Angaben als 'all' benennen, damit sie in alle Stimmen kopiert werden. 'skip' lässt einen Abschnitt weg. Nicht benannte Abschnitte werden ebenfalls ausgelassen.\n\n4. Vorschau oder PDF-Export wählen. Die fertigen PDFs werden in den gewählten Ordner geschrieben.\n\nÄnderungen werden lokal gespeichert. Die Erkennung ist eine Näherung; kontrolliere jede Seite. Kein Internet, keine Anmeldung.").setPositiveButton("OK",null).show();}
    private void pickPdf(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/pdf");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_PDF);}
    private void pickFolder(){if(!checkLabels())return;int missing=pageCount-pages.size();int empty=0;for(PageData p:pages.values())for(String n:p.names)if(n.isEmpty())empty++;if(missing>0||empty>0){new AlertDialog.Builder(this).setTitle("Unvollständige Partitur").setMessage(missing+" noch nicht bearbeitete Seiten, "+empty+" unbenannte Abschnitte. Diese werden beim Export ausgelassen.").setNegativeButton("Abbrechen",null).setPositiveButton("Trotzdem exportieren",(d,w)->launchFolder()).show();return;}launchFolder();}
    private void launchFolder(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);startActivityForResult(i,PICK_FOLDER);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK || data==null || data.getData()==null)return;Uri uri=data.getData();if(request==PICK_PDF)importPdf(uri);else if(request==PICK_FOLDER)export(uri);}
    private void importPdf(Uri uri){String name="Partitur";try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}catch(Exception ignored){}final String label=name;final File dir=new File(root,UUID.randomUUID().toString());dir.mkdirs();runTask("PDF wird importiert …",()->{try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(new File(dir,"score.pdf"))){if(in==null)throw new IOException("Datei nicht verfügbar");byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}try(PdfRenderer r=renderer(dir)){if(r.getPageCount()==0)throw new IOException("Leere PDF");}JSONObject j=new JSONObject();j.put("title",label);j.put("page",0);j.put("pages",new JSONObject());writeJson(dir,j);return dir;},v->{try{openProject(v);}catch(Exception e){error(e);}});}
    private PdfRenderer renderer(File dir)throws IOException {ParcelFileDescriptor fd=ParcelFileDescriptor.open(new File(dir,"score.pdf"),ParcelFileDescriptor.MODE_READ_ONLY);try{return new PdfRenderer(fd);}catch(RuntimeException e){fd.close();throw e;}}
    private Bitmap render(File dir,int index,int width)throws IOException {try(PdfRenderer r=renderer(dir);PdfRenderer.Page p=r.openPage(index)){return renderPage(p,width);}}
    private static Bitmap renderPage(PdfRenderer.Page p,int width){int h=Math.max(1,Math.round(width*(float)p.getHeight()/p.getWidth()));if((long)width*h>14000000L){double scale=Math.sqrt(14000000.0/(width*(double)h));width=Math.max(1,(int)(width*scale));h=Math.max(1,(int)(h*scale));}Bitmap b=Bitmap.createBitmap(width,h,Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);p.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);return b;}
    private List<Float> detect(Bitmap b){if(b==null)return Collections.emptyList();int w=b.getWidth(),h=b.getHeight();int[] pix=new int[w*h];b.getPixels(pix,0,w,0,0,w,h);List<Float> lines=StaffDetector.detect(pix,w,h);if(!pairMode)return lines;ArrayList<Float> result=new ArrayList<>();for(int i=1;i<lines.size();i+=2)result.add(lines.get(i));return result;}
    private PageData current(){PageData p=pages.get(pageIndex);if(p==null){p=new PageData();pages.put(pageIndex,p);}return p;}
    private void openProject(File dir)throws Exception {JSONObject j=new JSONObject(readText(new File(dir,"layout.json")));TreeMap<Integer,PageData> loaded=new TreeMap<>();JSONObject all=j.optJSONObject("pages");if(all!=null){Iterator<String> it=all.keys();while(it.hasNext()){String k=it.next();JSONObject obj=all.getJSONObject(k);PageData p=new PageData();JSONArray cuts=obj.getJSONArray("cuts"),names=obj.getJSONArray("names");p.cuts.clear();p.names.clear();for(int i=0;i<cuts.length();i++)p.cuts.add((float)cuts.getDouble(i));for(int i=0;i<names.length();i++)p.names.add(names.getString(i));if(p.names.size()!=p.cuts.size()+1)throw new IOException("Ungültige Projektdaten");p.initialized=true;loaded.put(Integer.parseInt(k),p);}}int count;try(PdfRenderer r=renderer(dir)){count=r.getPageCount();}project=dir;title=j.optString("title","Partitur");pages.clear();pages.putAll(loaded);pageCount=count;getPreferences(0).edit().putString("last",dir.getName()).apply();editor.setVisibility(View.VISIBLE);go(Math.max(0,Math.min(count-1,j.optInt("page",0))));}
    private void go(int index){if(project==null||index<0||index>=pageCount)return;try{Bitmap b=render(project,index,1200);if(preview!=null)preview.recycle();preview=b;pageIndex=index;PageData p=current();if(!p.initialized)p.reset(detect(b));selected=-1;addMode=false;refreshHint();previous.setEnabled(index>0);next.setEnabled(index<pageCount-1);pageLabel.setText((index+1)+" / "+pageCount);status.setText(title+" · lokal gespeichert");scroll.scrollTo(0,0);horizontal.scrollTo(0,0);score.requestLayout();score.invalidate();save();updateCoverage();}catch(Exception e){error(e);}}
    private void jump(){if(project==null||busy)return;EditText e=new EditText(this);e.setInputType(2);e.setText(String.valueOf(pageIndex+1));new AlertDialog.Builder(this).setTitle("Seite 1–"+pageCount).setView(e).setPositiveButton("Öffnen",(d,w)->{try{go(Integer.parseInt(e.getText().toString())-1);}catch(Exception ex){error(ex);}}).setNegativeButton("Abbrechen",null).show();}
    private void showProjects(){File[] dirs=root.listFiles(f->f.isDirectory()&&new File(f,"layout.json").exists());if(dirs==null||dirs.length==0){toast("Noch keine Projekte");return;}Arrays.sort(dirs,(a,b)->Long.compare(new File(b,"layout.json").lastModified(),new File(a,"layout.json").lastModified()));String[] labels=new String[dirs.length];for(int i=0;i<dirs.length;i++){try{labels[i]=new JSONObject(readText(new File(dirs[i],"layout.json"))).optString("title","Partitur");}catch(Exception e){labels[i]=dirs[i].getName();}}new AlertDialog.Builder(this).setTitle("Lokale Projekte ("+dirs.length+")").setItems(labels,(d,w)->new AlertDialog.Builder(this).setTitle(labels[w]).setItems(new String[]{"Öffnen","Projekt umbenennen","Projekt löschen"},(q,k)->{if(k==0){try{openProject(dirs[w]);}catch(Exception e){error(e);}}else if(k==1)renameProject(dirs[w],labels[w]);else confirmDelete(new File[]{dirs[w]});}).show()).setNeutralButton("Alle löschen",(d,w)->confirmDelete(dirs)).setNegativeButton("Schließen",null).show();}
    private void renameProject(File dir,String old){EditText e=new EditText(this);e.setSingleLine();e.setText(old);new AlertDialog.Builder(this).setTitle("Projektname").setView(e).setPositiveButton("Speichern",(d,w)->{String n=e.getText().toString().trim();if(n.isEmpty())return;try{JSONObject j=new JSONObject(readText(new File(dir,"layout.json")));j.put("title",n);writeJson(dir,j);if(dir.equals(project)){title=n;status.setText(title+" · lokal gespeichert");}}catch(Exception ex){error(ex);}}).setNegativeButton("Abbrechen",null).show();}
    private void confirmDelete(File[] dirs){new AlertDialog.Builder(this).setTitle(dirs.length==1?"Projekt löschen?":"Alle lokalen Projekte löschen?").setMessage("Die internen PDF-Kopien und Bearbeitungen werden dauerhaft gelöscht. Originaldateien und bereits exportierte PDFs bleiben erhalten.").setNegativeButton("Abbrechen",null).setPositiveButton("Endgültig löschen",(d,w)->{boolean active=false;for(File f:dirs)if(f.equals(project))active=true;if(active){project=null;pages.clear();pageCount=0;selected=-1;getPreferences(0).edit().remove("last").apply();if(preview!=null){preview.recycle();preview=null;}editor.setVisibility(View.GONE);status.setText("Partitur öffnen · Alles bleibt auf dem Gerät");}runTask("Lokale Projekte werden gelöscht …",()->{int done=0;for(File f:dirs){deleteTree(f);progress(++done,dirs.length,"Projekte gelöscht");}return done;},n->toast(n+" Projekt(e) gelöscht"));}).show();}
    private static void deleteTree(File f)throws IOException{File[] children=f.listFiles();if(children!=null)for(File c:children)deleteTree(c);if(f.exists()&&!f.delete())throw new IOException("Löschen fehlgeschlagen: "+f.getName());}
    private void updateCoverage(){if(progressLabel==null)return;int n=0;for(PageData p:pages.values()){boolean complete=p.initialized;for(String s:p.names)if(s.isEmpty())complete=false;if(complete)n++;}progressLabel.setText("Bearbeitet: "+n+" / "+pageCount+" Seiten · Zoom "+Math.round(zoom*100)+" %");}
    private void setZoom(float z){zoom=Math.max(1f,Math.min(3.5f,z));score.requestLayout();score.invalidate();updateCoverage();if(zoom==1)horizontal.scrollTo(0,0);}
    private void menu(){String[] choices={"Hilfe","Erkennungsmodus: "+(pairMode?"Klavier / zwei Systeme":"Einzelne Notenzeilen"),"PDF-Qualität: "+(vectorMode?"Original (Vektor)":"Raster / sichtbare Ausschnitte"),"Besetzungsvorlagen","Seitenübersicht","Zoom zurücksetzen","GitHub Repository"};new AlertDialog.Builder(this).setTitle("Menü").setItems(choices,(d,w)->{switch(w){case 0:help();break;case 1:chooseDetection();break;case 2:chooseQuality();break;case 3:presets();break;case 4:if(project!=null)jump();break;case 5:if(project!=null)setZoom(1);break;case 6:openExternal("https://github.com/pollhammer/NotenSplit-Offline");break;}}).show();}
    private void chooseDetection(){new AlertDialog.Builder(this).setTitle("Notensysteme erkennen").setSingleChoiceItems(new String[]{"Einzelne Notenzeilen (Chor, Orchester)","Je zwei Notenzeilen zusammen (Klavier)"},pairMode?1:0,(d,w)->{pairMode=w==1;getPreferences(0).edit().putBoolean("pairs",pairMode).apply();d.dismiss();toast("Modus gespeichert. Erkennen für bestehende Seiten erneut wählen.");}).setNegativeButton("Schließen",null).show();}
    private void chooseQuality(){new AlertDialog.Builder(this).setTitle("Exportqualität").setSingleChoiceItems(new String[]{"Originalqualität (Vektoren / eingebettete Bilder)","Raster (nur sichtbare Notenausschnitte)"},vectorMode?0:1,(d,w)->{vectorMode=w==0;getPreferences(0).edit().putBoolean("vector",vectorMode).apply();d.dismiss();if(vectorMode)new AlertDialog.Builder(this).setTitle("Hinweis zur Originalqualität").setMessage("Vektor-PDFs verwenden Ausschnittmasken. Nicht sichtbare Inhalte der ursprünglichen Partitur können in der PDF technisch erhalten bleiben. Für vertrauliche Einzelstimmen den Rastermodus verwenden.").setPositiveButton("OK",null).show();}).setNegativeButton("Schließen",null).show();}
    private void presets(){String raw=getPreferences(0).getString("presets","");ArrayList<String> entries=new ArrayList<>();for(String x:raw.split("\\n"))if(!x.trim().isEmpty())entries.add(x);entries.add("Neue Besetzung speichern …");new AlertDialog.Builder(this).setTitle("Besetzungsvorlagen").setItems(entries.toArray(new String[0]),(d,w)->{if(w==entries.size()-1){EditText e=new EditText(this);e.setHint("Sopran, Alt, Tenor, Bass");new AlertDialog.Builder(this).setTitle("Neue Besetzung").setView(e).setPositiveButton("Speichern",(q,k)->{String s=e.getText().toString().trim().replace('\n',',');if(!s.isEmpty())getPreferences(0).edit().putString("presets",raw.isEmpty()?s:raw+"\n"+s).apply();}).setNegativeButton("Abbrechen",null).show();}else{String s=entries.get(w);new AlertDialog.Builder(this).setTitle(s).setItems(new String[]{"Als Stimmenfolge verwenden","Vorlage löschen"},(q,k)->{if(k==0){getPreferences(0).edit().putString("lastSequence",s).apply();if(project!=null)nameSequence();else toast("Vorlage ausgewählt. Zuerst eine PDF öffnen.");}else{entries.remove(w);entries.remove(entries.size()-1);getPreferences(0).edit().putString("presets",android.text.TextUtils.join("\n",entries)).apply();}}).show();}}).setNegativeButton("Schließen",null).show();}

    private void changed(){save();score.invalidate();updateCoverage();}
    private void save(){if(project==null)return;try{JSONObject j=new JSONObject(), all=new JSONObject();j.put("title",title);j.put("page",pageIndex);for(Map.Entry<Integer,PageData> entry:pages.entrySet()){PageData p=entry.getValue();if(!p.initialized)continue;JSONObject x=new JSONObject();x.put("cuts",new JSONArray(p.cuts));x.put("names",new JSONArray(p.names));all.put(entry.getKey().toString(),x);}j.put("pages",all);writeJson(project,j);}catch(Exception e){error(e);}}
    private static void writeJson(File dir,JSONObject j)throws IOException {android.util.AtomicFile af=new android.util.AtomicFile(new File(dir,"layout.json"));FileOutputStream o=af.startWrite();try{o.write(j.toString().getBytes("UTF-8"));af.finishWrite(o);}catch(IOException e){af.failWrite(o);throw e;}}
    private static String readText(File f)throws IOException {android.util.AtomicFile af=new android.util.AtomicFile(f);return new String(af.readFully(),"UTF-8");}
    private void rename(){if(selected<0){toast("Zuerst einen Abschnitt antippen");return;}final int index=selected;PageData p=current();EditText input=new EditText(this);input.setSingleLine(true);input.setText(p.names.get(index));input.setHint("z. B. Klarinette 1, all, skip");new AlertDialog.Builder(this).setTitle("Abschnitt benennen").setView(input).setPositiveButton("Speichern",(d,w)->{p.names.set(index,input.getText().toString().trim());changed();}).setNegativeButton("Abbrechen",null).show();}
    private void removeLine(){PageData p=current();if(selected<0||p.cuts.isEmpty()){toast("Abschnitt neben der zu löschenden Linie antippen");return;}int idx=Math.min(selected,p.cuts.size()-1);new AlertDialog.Builder(this).setTitle("Trennlinie löschen?").setMessage("Der ausgewählte Abschnitt wird mit seinem Nachbarn verbunden.").setPositiveButton("Löschen",(d,w)->{p.remove(idx);selected=Math.min(selected,p.names.size()-1);changed();}).setNegativeButton("Abbrechen",null).show();}
    private void nameSequence(){EditText input=new EditText(this);input.setHint("Flöte, Oboe, Klarinette, Fagott");input.setText(getPreferences(0).getString("lastSequence",""));input.setSingleLine(false);new AlertDialog.Builder(this).setTitle("Wiederkehrende Stimmenfolge").setMessage("Instrumente mit Komma trennen. Die Reihenfolge beginnt auf jeder Seite neu. Bereits benannte Abschnitte bleiben erhalten; 'all' und 'skip' zählen nicht mit.").setView(input).setPositiveButton("Alle Seiten",(d,w)->{List<String> seq=new ArrayList<>();for(String s:input.getText().toString().split("[,;\\n]"))if(!s.trim().isEmpty())seq.add(s.trim());if(seq.isEmpty()){toast("Keine Namen eingegeben");return;}getPreferences(0).edit().putString("lastSequence",android.text.TextUtils.join(", ",seq)).apply();File dir=project;runTask("Seiten werden erkannt und benannt …",()->{TreeMap<Integer,PageData> result=copyPages();try(PdfRenderer r=renderer(dir)){for(int i=0;i<r.getPageCount();i++){PageData p=result.get(i);if(p==null){p=new PageData();try(PdfRenderer.Page pg=r.openPage(i)){Bitmap b=renderPage(pg,1200);try{p.reset(detect(b));}finally{b.recycle();}}result.put(i,p);}int pos=0;for(int k=0;k<p.names.size();k++){String old=p.names.get(k);if(common(old)||skip(old))continue;if(old.isEmpty())p.names.set(k,seq.get(pos%seq.size()));pos++;}progress(i+1,r.getPageCount(),"Seite "+(i+1)+" / "+r.getPageCount());}}return result;},result->{pages.clear();pages.putAll(result);changed();toast("Stimmenfolge zugewiesen – bitte kontrollieren");});}).setNegativeButton("Abbrechen",null).show();}
    private TreeMap<Integer,PageData> copyPages(){TreeMap<Integer,PageData> result=new TreeMap<>();for(Map.Entry<Integer,PageData> e:pages.entrySet()){PageData p=new PageData();p.cuts.addAll(e.getValue().cuts);p.names.clear();p.names.addAll(e.getValue().names);p.initialized=e.getValue().initialized;result.put(e.getKey(),p);}return result;}
    private static boolean common(String n){return "all".equalsIgnoreCase(n)||"alle".equalsIgnoreCase(n);}
    private static boolean skip(String n){return "skip".equalsIgnoreCase(n)||"auslassen".equalsIgnoreCase(n);}
    private LinkedHashSet<String> parts(){LinkedHashSet<String> s=new LinkedHashSet<>();for(PageData p:pages.values())for(String n:p.names)if(!n.isEmpty()&&!common(n)&&!skip(n))s.add(n);return s;}
    private boolean checkLabels(){if(parts().isEmpty()){toast("Zuerst mindestens eine Stimme benennen");return false;}return true;}
    private void choosePreview(){if(!checkLabels())return;String[] names=parts().toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Stimme für die Vorschau").setItems(names,(d,w)->{String n=names[w];File dir=project;TreeMap<Integer,PageData> data=copyPages();runTask("Vorschau wird erstellt …",()->{File f=new File(getCacheDir(),"preview.pdf");progressBase=0;progressTotal=Math.max(1,data.size());try(OutputStream out=new FileOutputStream(f)){createPart(dir,data,n,out);}return f;},f->showPreview(f,n,0));}).show();}
    private void showPreview(File f,String name,int index){try(PdfRenderer r=new PdfRenderer(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY));PdfRenderer.Page p=r.openPage(index)){Bitmap b=renderPage(p,1000);int count=r.getPageCount();ImageView image=new ImageView(this);image.setImageBitmap(b);image.setAdjustViewBounds(true);ScrollView sc=new ScrollView(this);sc.addView(image);AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(name+" · "+(index+1)+" / "+count).setView(sc).setNegativeButton("Schließen",null);if(index>0)dialog.setNeutralButton("‹ Seite",(d,w)->showPreview(f,name,index-1));if(index+1<count)dialog.setPositiveButton("Seite ›",(d,w)->showPreview(f,name,index+1));AlertDialog a=dialog.create();a.setOnDismissListener(d->{image.setImageDrawable(null);b.recycle();});a.show();}catch(Exception e){error(e);}}
    private void export(Uri tree){final File dir=project;final TreeMap<Integer,PageData> data=copyPages();final List<String> names=new ArrayList<>(parts());final String base=title.replaceFirst("(?i)\\.pdf$","");runTask("Einzelstimmen werden erzeugt …",()->{Uri folder=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));int count=0;for(String n:names){progressBase=count*data.size();progressTotal=Math.max(1,names.size()*data.size());File tmp=File.createTempFile("part-",".pdf",getCacheDir());try{try(OutputStream out=new FileOutputStream(tmp)){createPart(dir,data,n,out);}String filename=safe(base)+" - "+safe(n)+".pdf";Uri item=DocumentsContract.createDocument(getContentResolver(),folder,"application/pdf",filename);if(item==null)throw new IOException("Datei kann nicht angelegt werden: "+filename);try(InputStream in=new FileInputStream(tmp);OutputStream out=getContentResolver().openOutputStream(item)){if(out==null)throw new IOException("Ziel nicht beschreibbar");byte[] buf=new byte[65536];int len;while((len=in.read(buf))!=-1)out.write(buf,0,len);}count++;progress(count*data.size(),Math.max(1,names.size()*data.size()),"Stimme "+count+" / "+names.size());}finally{tmp.delete();}}return count;},count->new AlertDialog.Builder(this).setTitle("Export abgeschlossen").setMessage(count+" PDF-Einzelstimmen gespeichert. Nicht benannte Abschnitte wurden ausgelassen.").setPositiveButton("OK",null).show());}
    private static String safe(String n){String s=n.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]","_").trim();if(s.isEmpty())s="Stimme";return s.substring(0,Math.min(65,s.length()));}
    private void createPart(File dir,TreeMap<Integer,PageData> data,String name,OutputStream out)throws Exception {
        if(vectorMode){createVectorPart(dir,data,name,out);return;}
        int done=0;
        PdfDocument doc=new PdfDocument();
        PdfDocument.Page output=null;
        try(PdfRenderer r=new PdfRenderer(ParcelFileDescriptor.open(new File(dir,"score.pdf"),ParcelFileDescriptor.MODE_READ_ONLY))){
            int num=0;float y=0;Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);paint.setColor(Color.BLACK);
            for(Map.Entry<Integer,PageData> en:data.entrySet()){progress(progressBase+(++done),progressTotal,"Stimme "+name+" · Seite "+(en.getKey()+1));PageData p=en.getValue();boolean useful=false;for(String n:p.names)if(name.equals(n)||common(n))useful=true;if(!useful)continue;
                try(PdfRenderer.Page input=r.openPage(en.getKey())){Bitmap b=renderPage(input,2400);try{float scale=535f/b.getWidth();for(int k=0;k<p.names.size();k++){String n=p.names.get(k);if(!name.equals(n)&&!common(n))continue;int top=Math.max(0,Math.round(p.top(k)*b.getHeight())),bottom=Math.min(b.getHeight(),Math.round(p.bottom(k)*b.getHeight()));if(bottom<=top)continue;float localScale=Math.min(scale,752f/(bottom-top));float height=(bottom-top)*localScale;
                    if(output!=null&&y+height>805){doc.finishPage(output);output=null;}
                    if(output==null){output=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,++num).create());Canvas c=output.getCanvas();paint.setTextSize(13);c.drawText(name,30,27,paint);paint.setTextSize(9);c.drawText(""+num,550,27,paint);y=43;}
                    float drawnWidth=b.getWidth()*localScale;float x=(595-drawnWidth)/2;
                    output.getCanvas().drawBitmap(b,new Rect(0,top,b.getWidth(),bottom),new RectF(x,y,x+drawnWidth,y+height),paint);y+=height+9;
                }}finally{b.recycle();}}
            }if(output!=null){doc.finishPage(output);output=null;}if(num==0)throw new IOException("Keine Abschnitte für "+name);doc.writeTo(out);
        }finally{if(output!=null)doc.finishPage(output);doc.close();}
    }
        private void createVectorPart(File dir,TreeMap<Integer,PageData> data,String name,OutputStream out)throws Exception{
        try(com.tom_roush.pdfbox.pdmodel.PDDocument src=com.tom_roush.pdfbox.pdmodel.PDDocument.load(new File(dir,"score.pdf"),com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly());
            com.tom_roush.pdfbox.pdmodel.PDDocument dst=new com.tom_roush.pdfbox.pdmodel.PDDocument(com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly())){
            com.tom_roush.pdfbox.multipdf.PDFCloneUtility cloner=new com.tom_roush.pdfbox.multipdf.PDFCloneUtility(dst);
            com.tom_roush.pdfbox.pdmodel.PDPageContentStream stream=null;float cursor=0;int done=0;
            try{
                for(Map.Entry<Integer,PageData> entry:data.entrySet()){
                    progress(progressBase+(++done),progressTotal,"Stimme "+name+" · Seite "+(entry.getKey()+1));
                    PageData p=entry.getValue();boolean useful=false;for(String n:p.names)if(name.equals(n)||common(n))useful=true;if(!useful)continue;
                    com.tom_roush.pdfbox.pdmodel.PDPage original=src.getPage(entry.getKey());
                    com.tom_roush.pdfbox.pdmodel.common.PDRectangle box=original.getCropBox();
                    float x0=box.getLowerLeftX(),y0=box.getLowerLeftY(),w=box.getWidth(),h=box.getHeight();
                    int rot=((original.getRotation()%360)+360)%360;
                    float sw=(rot==90||rot==270)?h:w,sh=(rot==90||rot==270)?w:h;
                    if(sw<=0||sh<=0)throw new IOException("Ungültiges PDF-Seitenformat");
                    com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject form=new com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject(dst);
                    form.setBBox(box);
                    if(original.getResources()!=null)form.setResources(new com.tom_roush.pdfbox.pdmodel.PDResources((com.tom_roush.pdfbox.cos.COSDictionary)cloner.cloneForNewDocument(original.getResources().getCOSObject())));
                    try(InputStream in=original.getContents();OutputStream fo=form.getCOSObject().createOutputStream(com.tom_roush.pdfbox.cos.COSName.FLATE_DECODE)){byte[] buf=new byte[32768];int n;while((n=in.read(buf))!=-1)fo.write(buf,0,n);}
                    for(int i=0;i<p.names.size();i++){String n=p.names.get(i);if(!name.equals(n)&&!common(n))continue;
                        float top=p.top(i)*sh,bot=p.bottom(i)*sh,seg=bot-top;
                        float scale=Math.min(535f/sw,750f/Math.max(1,seg)),height=seg*scale;
                        if(stream==null||cursor-height<30){if(stream!=null)stream.close();com.tom_roush.pdfbox.pdmodel.PDPage page=new com.tom_roush.pdfbox.pdmodel.PDPage(com.tom_roush.pdfbox.pdmodel.common.PDRectangle.A4);dst.addPage(page);stream=new com.tom_roush.pdfbox.pdmodel.PDPageContentStream(dst,page);cursor=800;
                            stream.beginText();stream.setFont(com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA,10);stream.newLineAtOffset(30,817);stream.showText(name.replaceAll("[^\\x20-\\x7E]","?"));stream.endText();}
                        float left=(595-sw*scale)/2,bottom=cursor-height;
                        stream.saveGraphicsState();stream.addRect(left,bottom,sw*scale,height);stream.clip();
                        float tx=left,ty=bottom-(sh-bot)*scale;
                        stream.transform(new com.tom_roush.pdfbox.util.Matrix(scale,0,0,scale,tx,ty));
                        com.tom_roush.pdfbox.util.Matrix orient;
                        if(rot==90)orient=new com.tom_roush.pdfbox.util.Matrix(0,-1,1,0,-y0,w+x0);
                        else if(rot==180)orient=new com.tom_roush.pdfbox.util.Matrix(-1,0,0,-1,w+x0,h+y0);
                        else if(rot==270)orient=new com.tom_roush.pdfbox.util.Matrix(0,1,-1,0,h+y0,-x0);
                        else orient=new com.tom_roush.pdfbox.util.Matrix(1,0,0,1,-x0,-y0);
                        stream.transform(orient);stream.drawForm(form);stream.restoreGraphicsState();cursor=bottom-7;
                    }
                }
            }finally{if(stream!=null)stream.close();}
            if(dst.getNumberOfPages()==0)throw new IOException("Keine Abschnitte für "+name);dst.save(out);
        }
    }
    private interface Job<T>{T run()throws Exception;}private interface Done<T>{void accept(T result);}
    private <T>void runTask(String message,Job<T> job,Done<T> done){if(busy)return;busy=true;ProgressDialog progress=new ProgressDialog(this);progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);progress.setMax(100);progress.setIndeterminate(true);progress.setMessage(message);progress.setCancelable(false);activeProgress=progress;progress.show();worker.execute(()->{try{T v=job.run();runOnUiThread(()->{busy=false;activeProgress=null;progress.dismiss();if(!isFinishing())done.accept(v);});}catch(Exception e){runOnUiThread(()->{busy=false;activeProgress=null;progress.dismiss();if(!isFinishing())error(e);});}});}
    private void progress(int completed,int total,String msg){final int value=Math.min(100,Math.max(0,Math.round(completed*100f/Math.max(1,total))));runOnUiThread(()->{if(activeProgress!=null){activeProgress.setIndeterminate(false);activeProgress.setProgress(value);activeProgress.setMessage(msg);}});}

    private void openExternal(String url){try{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));i.addCategory(Intent.CATEGORY_BROWSABLE);startActivity(i);}catch(ActivityNotFoundException e){toast("Kein Browser verfügbar");}}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void error(Exception e){new AlertDialog.Builder(this).setTitle("Fehler").setMessage(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()).setPositiveButton("OK",null).show();}
    private class ScoreView extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);private int drag=-1;private float downX,downY;private long lastTap=0;private int lastSegment=-1;
        ScoreView(){super(MainActivity.this);setBackgroundColor(Color.WHITE);}
        @Override protected void onMeasure(int ws,int hs){int base=horizontal!=null&&horizontal.getWidth()>0?horizontal.getWidth():getResources().getDisplayMetrics().widthPixels-dp(16);int w=Math.max(1,Math.round(base*zoom));int h=preview==null?dp(200):Math.round(w*(float)preview.getHeight()/preview.getWidth());setMeasuredDimension(w,h);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);if(preview==null)return;float w=getWidth(),h=getHeight();p.setColor(Color.WHITE);c.drawBitmap(preview,null,new RectF(0,0,w,h),p);PageData d=current();for(int i=0;i<d.names.size();i++){float a=d.top(i)*h,b=d.bottom(i)*h;if(i==selected){p.setColor(0x3027aa98);c.drawRect(0,a,w,b,p);}String n=d.names.get(i);if(!n.isEmpty()){p.setTextSize(dp(10));float box=Math.min(w,p.measureText(n)+dp(10));p.setColor(0xc4176c65);c.drawRect(0,a,box,Math.min(b,a+dp(17)),p);p.setColor(Color.WHITE);c.save();c.clipRect(0,a,box,b);c.drawText(n,dp(6),a+dp(12),p);c.restore();}}
            p.setStrokeWidth(dp(1.3f));for(float line:d.cuts){float y=line*h;p.setColor(0xffd74743);c.drawLine(0,y,w,y,p);c.drawCircle(w-dp(10),y,dp(5),p);}}
        @Override public boolean onTouchEvent(android.view.MotionEvent e){if(preview==null||busy)return false;float y=Math.max(0,Math.min(.99999f,e.getY()/getHeight()));PageData d=current();switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();drag=-1;if(!addMode){float best=dp(8);for(int i=0;i<d.cuts.size();i++){float dist=Math.abs(e.getY()-d.cuts.get(i)*getHeight());if(dist<best){best=dist;drag=i;}}}if(drag>=0)getParent().requestDisallowInterceptTouchEvent(true);return true;
            case MotionEvent.ACTION_MOVE:if(drag>=0){float lo=drag==0?.008f:d.cuts.get(drag-1)+.008f,hi=drag==d.cuts.size()-1?.992f:d.cuts.get(drag+1)-.008f;d.cuts.set(drag,Math.max(lo,Math.min(hi,y)));invalidate();}return true;
            case MotionEvent.ACTION_UP:if(drag>=0){drag=-1;getParent().requestDisallowInterceptTouchEvent(false);changed();return true;}if(Math.abs(e.getX()-downX)>dp(12)||Math.abs(e.getY()-downY)>dp(12))return true;if(addMode){d.insert(y);addMode=false;refreshHint();selected=d.segment(y);changed();}else{selected=d.segment(y);invalidate();long now=SystemClock.uptimeMillis();if(lastSegment==selected&&now-lastTap<350){lastTap=0;rename();}else{lastTap=now;lastSegment=selected;}}performClick();return true;
            case MotionEvent.ACTION_CANCEL:if(drag>=0){drag=-1;changed();}getParent().requestDisallowInterceptTouchEvent(false);return true;
            default:return true;
        }}
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
