package chatpdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

@RestController
public class PdfController {

    @Value("${openai.api.key}")
    private String apiKey;

    private String pdfText = "";

    @GetMapping("/")
    public String home() {
        return "Backend is working!";
    }

    @PostMapping("/upload")
    public String uploadPdf(@RequestParam("file") MultipartFile file) throws IOException {

        PDDocument document = PDDocument.load(file.getInputStream());
        PDFTextStripper stripper = new PDFTextStripper();

        pdfText = stripper.getText(document);
        document.close();

        return "PDF uploaded successfully!";
    }

    @PostMapping("/ask")
    public String askQuestion(@RequestParam String question) throws IOException {

        String prompt = "Answer this question from the following text:\n"
                + pdfText + "\nQuestion: " + question;

        return callOpenAI(prompt);
    }

    private String callOpenAI(String prompt) throws IOException {

        URL url = new URL("https://api.openai.com/v1/responses");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        conn.setRequestMethod("POST");
        conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        String safePrompt = prompt.replace("\"", "\\\"").replace("\n", " ");

        String body = "{"
                + "\"model\":\"gpt-4o-mini\","
                + "\"input\":\"" + safePrompt + "\""
                + "}";


        OutputStream os = conn.getOutputStream();
        os.write(body.getBytes());
        os.flush();

        BufferedReader br;

        if (conn.getResponseCode() >= 400) {
            br = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
        } else {
            br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        }
        StringBuilder response = new StringBuilder();
        String line;

        while ((line = br.readLine()) != null) {
            response.append(line);
        }

        return response.toString();
    }
}