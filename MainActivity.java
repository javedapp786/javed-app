package com.javed.smartkhata;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private KhataDatabaseHelper db;
    private EditText customer, item, amount, restoreBox;
    private TextView result, photoText;
    private Spinner typeSpinner;
    private TextToSpeech tts;
    private ActivityResultLauncher<Intent> photoPicker;
    private ActivityResultLauncher<Intent> speechLauncher;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        db = new KhataDatabaseHelper(this);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ur"));
        });
        buildScreen();
        registerLaunchers();
    }

    private void registerLaunchers() {
        photoPicker = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), r -> {
                    if (r.getResultCode() == RESULT_OK && r.getData() != null) {
                        Uri uri = r.getData().getData();
                        if (uri != null) readPhoto(uri);
                    }
                });
        speechLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), r -> {
                    if (r.getResultCode() == RESULT_OK && r.getData() != null) {
                        ArrayList<String> matches = r.getData()
                                .getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                        if (matches != null && !matches.isEmpty()) handleVoice(matches.get(0));
                    }
                });
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 28, 36, 36);
        scroll.addView(root);

        TextView heading = new TextView(this);
        heading.setText("JAVED SMART KHATA");
        heading.setTextSize(25);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, 8, 0, 24);
        root.addView(heading);

        customer = field("گاہک کا نام / Customer name", root);
        item = field("سامان یا تفصیل / Item details", root);
        amount = field("رقم / Amount", root);
        typeSpinner = new Spinner(this);
        String[] types = {"ادھار (Udhaar)", "جمع (Jama)"};
        typeSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, types));
        root.addView(typeSpinner);

        addButton(root, "انٹری محفوظ کریں / Save entry", v -> saveEntry());
        addButton(root, "گاہک کا کھاتہ دیکھیں / View customer", v -> viewCustomer());
        addButton(root, "تمام گاہک / Customer list", v -> showCustomers());
        addButton(root, "آواز سے پوچھیں / Voice query", v -> startVoice());
        addButton(root, "کھاتے کی تصویر منتخب کریں / Select khata photo", v -> choosePhoto());

        photoText = new TextView(this);
        photoText.setText("تصویر سے پڑھی گئی عبارت یہاں دکھائی جائے گی۔ ہر رقم خود چیک کرکے درج کریں۔");
        photoText.setPadding(0, 12, 0, 12);
        root.addView(photoText);

        result = new TextView(this);
        result.setTextSize(16);
        result.setTextIsSelectable(true);
        result.setPadding(0, 24, 0, 24);
        root.addView(result);

        addButton(root, "حساب آواز میں سنیں / Speak result",
                v -> { if (tts != null && result.getText().length() > 0)
                    tts.speak(result.getText().toString(), TextToSpeech.QUEUE_FLUSH, null, "khata"); });

        addButton(root, "بیک اپ شیئر کریں / Export backup", v -> shareBackup());

        restoreBox = field("Restore JSON یہاں پیسٹ کریں", root);
        addButton(root, "موجودہ ڈیٹا بدل کر Restore کریں", v -> restoreBackup());

        setContentView(scroll);
    }

    private EditText field(String hint, LinearLayout root) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(false);
        root.addView(e, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return e;
    }

    private void addButton(LinearLayout root, String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(listener);
        root.addView(b);
    }

    private void saveEntry() {
        String c = customer.getText().toString().trim();
        String i = item.getText().toString().trim();
        String a = amount.getText().toString().trim().replace(',', '.');
        if (c.isEmpty() || i.isEmpty() || a.isEmpty()) {
            toast("گاہک، سامان اور رقم درج کریں"); return;
        }
        try {
            double value = Double.parseDouble(a);
            if (value <= 0 || !Double.isFinite(value)) throw new NumberFormatException();
            String type = typeSpinner.getSelectedItemPosition() == 1 ? "JAMA" : "UDHAAR";
            long id = db.addEntry(c, i, type, value);
            if (id < 0) { toast("انٹری محفوظ نہیں ہوئی"); return; }
            amount.setText("");
            item.setText("");
            result.setText(db.getCustomerKhataText(c));
            toast("انٹری محفوظ ہوگئی");
        } catch (NumberFormatException ex) {
            toast("درست رقم درج کریں");
        }
    }

    private void viewCustomer() {
        String c = customer.getText().toString().trim();
        if (c.isEmpty()) { toast("پہلے گاہک کا نام لکھیں"); return; }
        result.setText(db.getCustomerKhataText(c));
    }

    private void showCustomers() {
        String names = db.getCustomerNames();
        result.setText(names.isEmpty() ? "ابھی کوئی گاہک محفوظ نہیں" : names);
    }

    private void startVoice() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "اپنا سوال بولیں");
        try { speechLauncher.launch(intent); }
        catch (Exception e) { toast("اس فون میں Speech Recognition دستیاب نہیں"); }
    }

    private void handleVoice(String spoken) {
        customer.setText(spoken);
        String name = spoken.replace("کا حساب", "").replace("کا کھاتہ", "")
                .replace("حساب بتاؤ", "").replace("حساب بتائیں", "").trim();
        if (!name.isEmpty()) {
            String report = db.getCustomerKhataText(name);
            result.setText("آپ نے کہا: " + spoken + "\\n\\n" + report);
            if (tts != null) tts.speak(report, TextToSpeech.QUEUE_FLUSH, null, "voice-answer");
        } else {
            result.setText("آپ نے کہا: " + spoken + "\\nگاہک کا نام واضح نہیں ہوا۔");
        }
    }

    private void choosePhoto() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        photoPicker.launch(intent);
    }

    private void readPhoto(Uri uri) {
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    .process(image)
                    .addOnSuccessListener(text -> {
                        photoText.setText("تصویر سے شناخت شدہ عبارت:\\n" + text.getText() +
                                "\\n\\nاہم: OCR غلطی کر سکتا ہے۔ اصل بہی سے رقم کی تصدیق کریں؛ ابھی خودکار انٹری نہیں ہوگی۔");
                    })
                    .addOnFailureListener(e -> toast("تصویر پڑھنے میں ناکامی"));
        } catch (IOException e) {
            toast("تصویر کھول نہیں سکے");
        }
    }

    private void shareBackup() {
        try {
            String json = db.exportKhataOnlyJson();
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/json");
            send.putExtra(Intent.EXTRA_SUBJECT, "JAVED SMART KHATA Backup");
            send.putExtra(Intent.EXTRA_TEXT, json);
            startActivity(Intent.createChooser(send, "Backup share کریں"));
        } catch (JSONException e) { toast("بیک اپ نہیں بن سکا"); }
    }

    private void restoreBackup() {
        String json = restoreBox.getText().toString().trim();
        if (json.isEmpty()) { toast("پہلے Backup JSON پیسٹ کریں"); return; }
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Restore کی تصدیق")
                .setMessage("یہ عمل موجودہ کھاتہ ریکارڈ مٹا کر بیک اپ کے ریکارڈ بحال کرے گا۔ پہلے موجودہ ڈیٹا کا بیک اپ ضرور لیں۔")
                .setNegativeButton("منسوخ", null)
                .setPositiveButton("Restore", (d, w) -> {
                    try {
                        int count = db.restoreKhataOnlyJson(json, true);
                        toast(count + " ریکارڈ بحال ہوئے");
                    } catch (Exception e) { toast("Restore ناکام: JSON درست نہیں"); }
                }).show();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        db.close();
        super.onDestroy();
    }
}
