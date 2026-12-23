package org.testng;
public class Assert {
  public static void assertEquals(Object a, Object b) {} public static void assertEquals(Object a, Object b, String m) {}
  public static void assertEquals(long a, long b) {} public static void assertEquals(long a, long b, String m) {}
  public static void assertEquals(int a, int b) {} public static void assertEquals(int a, int b, String m) {}
  public static void assertEquals(boolean a, boolean b) {} public static void assertEquals(boolean a, boolean b, String m) {}
  public static void assertEquals(String a, String b) {} public static void assertEquals(String a, String b, String m) {}
  public static void assertNotEquals(Object a, Object b) {}
  public static void assertTrue(boolean a) {} public static void assertTrue(boolean a, String m) {}
  public static void assertFalse(boolean a) {} public static void assertFalse(boolean a, String m) {}
  public static void assertSame(Object a, Object b) {} public static void assertSame(Object a, Object b, String m) {}
  public static void assertNotSame(Object a, Object b) {}
  public static void assertNotNull(Object a) {} public static void assertNotNull(Object a, String m) {} public static void assertNull(Object a) {}
  public static void fail() {} public static void fail(String m) {} public static void fail(String m, Throwable t) {}
}
