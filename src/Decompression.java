import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;

public class Decompression {
    public byte[] deccompressFile(String file_path) throws NoSuchAlgorithmException, IOException {
        MessageDigest decompressSHA = MessageDigest.getInstance("SHA-256");
        long current = System.currentTimeMillis();
        HashMap<String, byte[]> header = new HashMap<>();
        int padding = 0;
        long readBytes = 0;
        File file = new File(file_path);
        String parent_path = file.getParent();
        String fileName = file.getName();
        int index = fileName.lastIndexOf(".hc");
        if (index > 0)
                fileName = fileName.substring(0, index);
        String org_file_path;
        if (parent_path != null)
            org_file_path = parent_path + File.separator + "extracted." + fileName;
        else
            org_file_path = "extracted." + fileName;
        long NumberOfBytes = file.length() - 4;
        FileOutputStream org_file = new FileOutputStream(org_file_path, true);
        BufferedOutputStream write_buffer = new BufferedOutputStream(org_file, 1024 * 1024 * 10);
        FileInputStream in_file = new FileInputStream(file_path);
        DataInputStream input_file = new DataInputStream(in_file);
        int numOfEntities = input_file.readInt();
        readBytes += 4;
        for (int i = 0; i < numOfEntities; i++) {
            int byte_array_size = input_file.readInt();
            byte[] byte_array = input_file.readNBytes(byte_array_size);
            int bit_string_length = input_file.readInt();
            byte[] bit_array = input_file.readNBytes((bit_string_length + 7) / 8);
            readBytes += 4 + 4 + byte_array_size + (bit_string_length + 7) / 8;
            StringBuilder bitString = new StringBuilder();
            for (int j = 0; j < bit_array.length; j++) {
                // i use this part of code to map byte value to string of bits
                bitString.append(
                        String.format("%8s", Integer.toBinaryString(bit_array[j] & 0xFF)).replace(' ', '0'));
            }
            String bit_string = bitString.toString().substring(0, bit_string_length);
            header.put(bit_string, byte_array);
        }
        byte[] data = new byte[1024 * 1024 * 10];
        int actualNumOfBytes;
        StringBuilder bit_string = new StringBuilder();
        while (readBytes < NumberOfBytes && (actualNumOfBytes = input_file.read(data, 0,
                (int) Math.min(1024 * 1024 * 10, NumberOfBytes - readBytes))) != -1) {
            if (NumberOfBytes - readBytes <= 1024 * 1024 * 10) {
                padding = input_file.readInt();
            }
            // String remainder = getActualFileBytes(header, data, org_file, padding,
            // bit_string, actualNumOfBytes,digest);
            String remainder = getActualFileBytes(header, data, write_buffer, padding, bit_string,
                    actualNumOfBytes, decompressSHA);
            readBytes += actualNumOfBytes;
            bit_string = new StringBuilder();
            bit_string.append(remainder);
        }
        write_buffer.flush();
        input_file.close();
        System.out.println("Decompression is done");
        System.out.println("The Decompression Time is " + (System.currentTimeMillis() - current) / 1000 + " sec "
                + (System.currentTimeMillis() - current) % 1000 + " ms");
        return decompressSHA.digest();
    }

    private String getActualFileBytes(HashMap<String, byte[]> header, byte[] data, BufferedOutputStream org_file,
            int padding, StringBuilder bit_data, int actualNumOfBytes, MessageDigest decompressSHA) throws IOException {
        for (int j = 0; j < actualNumOfBytes; j++) {
            // i use this part of code to map byte value to string of bits
            bit_data.append(String.format("%8s", Integer.toBinaryString(data[j] & 0xFF)).replace(' ', '0'));
        }
        int start = 0;
        for (int i = 1; i <= bit_data.length() - padding; i++) {
            String bits = bit_data.substring(start, i);
            if (header.containsKey(bits)) {
                org_file.write((header.get(bits)));
                decompressSHA.update(header.get(bits));
                start = i;
            }
        }
        if (start == bit_data.length() - padding)
            return "";
        return bit_data.substring(start);
    }
}