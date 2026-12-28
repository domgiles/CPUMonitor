package com.dom.cpumonitor;


import com.dom.cpumonitor.jaxb.CPUMonitor;
import com.dom.cpumonitor.jaxb.MonitoredNode;
import com.dom.cpumonitor.jaxb.ObjectFactory;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import java.security.GeneralSecurityException;

import java.util.logging.Logger;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.PBEParameterSpec;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.Marshaller;
import javax.xml.bind.Unmarshaller;

import sun.misc.BASE64Decoder;
import sun.misc.BASE64Encoder;


public class CPUMonitorConfigFactory {
  
  private static final Logger logger = Logger.getLogger(CPUMonitorConfigFactory.class.getName());
  
  public static CPUMonitor getCPUMonitorFactory(File file) throws Exception {
      
    logger.finest("Opening file : " + file.getAbsolutePath());
    if (file.exists()) {
      JAXBContext jaxbcontext = JAXBContext.newInstance(CPUMonitor.class);
      Unmarshaller unmarshaller = jaxbcontext.createUnmarshaller();
      CPUMonitor cpumonitor = (CPUMonitor)unmarshaller.unmarshal(file);
      
        if (encryptPasswords(cpumonitor)) {
          logger.finest("Passwords in clear text. Encrypting them");
          saveCPUMonitorFactory(cpumonitor,file);
        }
        logger.finest("Nodes to monitor = " + cpumonitor.getMonitoredNode().size());
        return cpumonitor;
      
    } else {
      ObjectFactory of = new ObjectFactory();
      return of.createCPUMonitor();
    }

  }

  public static boolean  encryptPasswords(CPUMonitor cpuMonitor) throws Exception {

    boolean passwordChanged = false;
    for (MonitoredNode monitioredNode : cpuMonitor.getMonitoredNode()) {
      String password = monitioredNode.getPassword();
      if (!password.startsWith("enc(")) {
        String encryptedPassword = encrypt(password);
        monitioredNode.setPassword("enc(" + encryptedPassword + ")");
        passwordChanged = true;
      }
    }
    return passwordChanged;
  }

  private static final char[] PASSWORD = "cA0TcCVrSvczVd3cXmlN".toCharArray();
  private static final byte[] SALT = { (byte)0xde, (byte)0x33, (byte)0x10, (byte)0x12, (byte)0xde, (byte)0x33, (byte)0x10, (byte)0x12, };

  public static String encrypt(String property) throws GeneralSecurityException {
    SecretKeyFactory keyFactory = SecretKeyFactory.getInstance("PBEWithMD5AndDES");
    SecretKey key = keyFactory.generateSecret(new PBEKeySpec(PASSWORD));
    Cipher pbeCipher = Cipher.getInstance("PBEWithMD5AndDES");
    pbeCipher.init(Cipher.ENCRYPT_MODE, key, new PBEParameterSpec(SALT, 20));
    return base64Encode(pbeCipher.doFinal(property.getBytes()));
  }

  private static String base64Encode(byte[] bytes) {
    // NB: This class is internal, and you probably should use another impl
    return new BASE64Encoder().encode(bytes);
  }

  public static String decrypt(String property) throws GeneralSecurityException, IOException {
    SecretKeyFactory keyFactory = SecretKeyFactory.getInstance("PBEWithMD5AndDES");
    SecretKey key = keyFactory.generateSecret(new PBEKeySpec(PASSWORD));
    Cipher pbeCipher = Cipher.getInstance("PBEWithMD5AndDES");
    pbeCipher.init(Cipher.DECRYPT_MODE, key, new PBEParameterSpec(SALT, 20));
    return new String(pbeCipher.doFinal(base64Decode(property)));
  }

  private static byte[] base64Decode(String property) throws IOException {
    // NB: This class is internal, and you probably should use another impl
    return new BASE64Decoder().decodeBuffer(property);
  }

  public static void saveCPUMonitorFactory(CPUMonitor cpuMonitor, File file) throws Exception {
    JAXBContext jaxbcontext = JAXBContext.newInstance("com.dom.cpumonitor.jaxb");
    Marshaller marshaller = jaxbcontext.createMarshaller();
    marshaller.setProperty("jaxb.formatted.output", true);
    marshaller.marshal(cpuMonitor, new FileWriter(file));
    logger.finest("Saving file : " + file.getAbsolutePath());
  }

}
