package app.pocket;

import android.app.Activity;
import android.view.View;

/** Public Android integration surface (does not require booting the framework). */
public final class VncViewTest {
  public static void main(String[] args) throws Exception {
    Class<?> view = Class.forName("app.pocket.VncView", false, VncViewTest.class.getClassLoader());
    if (!View.class.isAssignableFrom(view)
        || view.getConstructor(Activity.class, int.class, String.class) == null
        || view.getMethod("close").getReturnType() != void.class) throw new AssertionError();
    System.out.println("PASS Android view integration API");
  }
}
