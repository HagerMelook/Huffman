import java.io.IOException;
import java.security.NoSuchAlgorithmException;

public class Main {
    public static void main(String[] args) throws NoSuchAlgorithmException, IOException {
        char choice = args[0].charAt(0);
        String file_path = args[1];
        byte[] compressSHA = null;
        byte[] decompressSHA = null;
        if (choice == 'c') {
            int n = Integer.parseInt(args[2]);
            Compression compression = new Compression();
            compressSHA = compression.compressFile(file_path, n);
        }
        if (choice == 'd') {
            Decompression decompression = new Decompression();
            decompressSHA = decompression.deccompressFile(file_path);
        }
        // System.out.println(MessageDigest.isEqual(compressSHA, decompressSHA));
    }
}
