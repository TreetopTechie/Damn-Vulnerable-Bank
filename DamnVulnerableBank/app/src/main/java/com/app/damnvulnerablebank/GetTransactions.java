package com.app.damnvulnerablebank;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GetTransactions extends AppCompatActivity {

        RecyclerView recyclerView;
        List<TransactionRecords> trecords;
        private TextView emptyView;


    Adapter adapter;

    private static final int STORAGE_PERMISSION_CODE = 101;
    // Raw transaction rows (from,to,amount) used to build the downloadable CSV
    private final StringBuilder csvContent = new StringBuilder("from_account,to_account,amount\n");


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transactions);

        recyclerView=findViewById(R.id.transt);
        trecords=new ArrayList<>();
        emptyView = findViewById(R.id.empty_view);
        extractRecords();

        Button exportButton = findViewById(R.id.export_btn);
        exportButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ContextCompat.checkSelfPermission(GetTransactions.this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        == PackageManager.PERMISSION_GRANTED) {
                    exportTransactions();
                } else {
                    ActivityCompat.requestPermissions(GetTransactions.this,
                            new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, STORAGE_PERMISSION_CODE);
                }
            }
        });

    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == STORAGE_PERMISSION_CODE && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            exportTransactions();
        } else if (requestCode == STORAGE_PERMISSION_CODE) {
            Toast.makeText(getApplicationContext(), "Storage permission denied", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Saves the transaction history as a plain-text CSV in the shared public
     * Downloads directory.
     *
     * VULNERABILITY (Insecure data storage): the file is unencrypted, has a
     * predictable name and lives in shared external storage, so any app with
     * storage access (or anyone with the device) can read the user's
     * financial data.
     */
    private void exportTransactions() {
        File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File file = new File(dir, "dvba_transactions.csv");
        try {
            FileWriter writer = new FileWriter(file);
            writer.write(csvContent.toString());
            writer.close();
            Toast.makeText(getApplicationContext(), "Saved to " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getApplicationContext(), "Could not save file", Toast.LENGTH_SHORT).show();
        }
    }

    private void extractRecords() {
        SharedPreferences sharedPreferences = getSharedPreferences("apiurl", Context.MODE_PRIVATE);
        final String url  = sharedPreferences.getString("apiurl",null);
        String endpoint="/api/transactions/view";
        final String finalurl = url + endpoint;
        RequestQueue queue = Volley.newRequestQueue(this);
        JsonObjectRequest jsonArrayRequest = new JsonObjectRequest(Request.Method.POST, finalurl, null,
                new Response.Listener<JSONObject>() {
            @Override
            public void onResponse(JSONObject response) {

                    try {

                        JSONObject decryptedResponse = new JSONObject(EncryptDecrypt.decrypt(response.get("enc_data").toString()));

                        // Check for error message
                        if(decryptedResponse.getJSONObject("status").getInt("code") != 200) {
                            Toast.makeText(getApplicationContext(), "Error: " + decryptedResponse.getJSONObject("data").getString("message"), Toast.LENGTH_SHORT).show();
                            return;
                            // This is buggy. Need to call Login activity again if incorrect credentials are given
                        }

                        JSONArray jsonArray = decryptedResponse.getJSONArray("data");
                        for(int i = 0; i < jsonArray.length(); i++) {


                            JSONObject transrecobject = jsonArray.getJSONObject(i);
                            TransactionRecords trecorder = new TransactionRecords();
                            trecorder.setFromaccnt(transrecobject.getString("from_account").toString());
                            trecorder.setToaccnt(transrecobject.getString("to_account").toString());
                            trecorder.setAmount(transrecobject.getString("amount").toString());
                            trecords.add(trecorder);
                            csvContent.append(transrecobject.getString("from_account")).append(",")
                                    .append(transrecobject.getString("to_account")).append(",")
                                    .append(transrecobject.getString("amount")).append("\n");
                        }

                    } catch (JSONException e) {
                        e.printStackTrace();
                    }

                recyclerView.setLayoutManager(new LinearLayoutManager(getApplicationContext()));
                adapter=new Adapter(getApplicationContext(),trecords);
                recyclerView.setAdapter(adapter);
                Integer count=adapter.getItemCount();
                if (count == 0) {
                    recyclerView.setVisibility(View.GONE);
                    emptyView.setVisibility(View.VISIBLE);
                }
                else {
                    recyclerView.setVisibility(View.VISIBLE);
                    emptyView.setVisibility(View.GONE);
                }
                }

        }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Toast.makeText(getApplicationContext(), "Something went wrong", Toast.LENGTH_SHORT).show();
            }
        }){
                @Override
                public Map getHeaders() throws AuthFailureError {
                SharedPreferences sharedPreferences = getSharedPreferences("jwt", Context.MODE_PRIVATE);
                final String retrivedToken  = sharedPreferences.getString("accesstoken",null);
                HashMap headers=new HashMap();
                headers.put("Authorization","Bearer "+retrivedToken);
                return headers;
        }};

        queue.add(jsonArrayRequest);
        queue.getCache().clear();
    }
}