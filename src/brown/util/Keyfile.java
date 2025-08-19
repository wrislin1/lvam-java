package brown.util;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UnsupportedEncodingException;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.swing.JFileChooser;

public final class Keyfile {
	private static String companyName;
	
	public static String getCompanyName() {
		return companyName;
	}

	private static File locateKeyfile() {
		File f = new File(new File(Strings.getWorkingPath()).getParentFile(), "keyfile.dat");
		if ( f.exists() )
			return f;
		
		JFileChooser fc = new JFileChooser();
		fc.setDialogTitle("Locate keyfile...");
		fc.setCurrentDirectory(f.getParentFile());
		fc.setSelectedFile(f);
		if ( fc.showOpenDialog(null) != JFileChooser.APPROVE_OPTION )
			return null;
		
		fc.getSelectedFile().renameTo(f);
		return f;
	}
	
	private static String decrypt(byte[] vals) throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException, UnsupportedEncodingException, IllegalBlockSizeException, BadPaddingException, InvalidKeySpecException {
		X509EncodedKeySpec spec = new X509EncodedKeySpec(getPublicKey());
		KeyFactory rsaFact = KeyFactory.getInstance("RSA");
		RSAPublicKey key = (RSAPublicKey) rsaFact.generatePublic(spec);
		
		Cipher cipher = Cipher.getInstance("RSA");
		cipher.init(Cipher.DECRYPT_MODE, key);
		byte[] decrypted = cipher.doFinal(vals);
		return new String(decrypted, "UTF8");
	}
	
	public static boolean load() {
		File f = locateKeyfile();
		if ( f == null )
			return false;
		
		byte[] vals = null;
		try {
			RandomAccessFile in = new RandomAccessFile(f, "r");
			try {
				int n = in.readInt();
				vals = new byte[n];
				in.read(vals);
			} finally {
				in.close();
			}
		} catch (IOException e) {
			e.printStackTrace();
			return false;
		}
		
		String s;
		try {
			s = decrypt(vals);
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}
		if ( !s.substring(0, 4).equals("LVAM") )
			return false;
		companyName = s.substring(4);
		return true;
	}
	
	
	private static byte[] getPublicKey() {
		return new byte[] {
				  48, -127,  -97,   48,   13, 
				   6,    9,   42, -122,   72, 
				-122,   -9,   13,    1,    1, 
				   1,    5,    0,    3, -127, 
				-115,    0,   48, -127, -119, 
				   2, -127, -127,    0,  -96, 
				  39,  -82,   68, -118,   27, 
				 -89,  -36,   31,  -85,  -96, 
				 -32,  -92,  -61,    1,  -93, 
				  50,  -57, -110,   62,   64, 
				-113,  116, -106,   -4,  -52, 
				 -91,  112, -125,  -44,  -57, 
				 -20,  104,  -62,   58,   83, 
				 -16,   78,   87,   98,  -71, 
				  45,  -80, -107,   18,  -89, 
				 104,   44,  -15,  100,  -59, 
				 102,  -69, -116,  -34,   17, 
				  38,  -28, -118,  -50,   87, 
				 -56,   22,   -1,  -31,   -7, 
				  15,  -38,  -93,  -25,   78, 
				-104, -120,   29,  -69,   36, 
				  15,    4,  -69,   32,  -17, 
				  -6,   42,  -13,   -3,   74, 
				 112,  -23,  -84,  -39,   -7, 
				 -60, -126,   38,   10,  -27, 
				 118,  -77,  -73,   30,   45, 
				  60,  -93,  -48,  -30, -103, 
				  23,  -91,  -14,   -3,   -8, 
				-115,    9,  -75,  -21,  -20, 
				 -90,  -98,   78,  112,  -99, 
				  80,  -10,    2,   54,   83, 
				  97,  -57,    2,    3,    1, 
				   0,    1, };
	}

	public static void main(String[] args) {
		load();
	}

}
