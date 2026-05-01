

import java.io.File;
import java.lang.reflect.Field;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;

public class Test<C> {
	public Class LoadClass(String directory, String classpath, Class<C> parentClass) throws ClassNotFoundException {
		File pluginsDir = new File(System.getProperty("user.dir") + directory);
		for (File jar : pluginsDir.listFiles()) {
			try {
				ClassLoader loader = URLClassLoader.newInstance(new URL[] { jar.toURL() }, getClass().getClassLoader());
				Class<?> clazz = Class.forName(classpath, true, loader);
				return clazz;
//				Class<? extends C> newClass = clazz.asSubclass(parentClass);
//				// Apparently its bad to use Class.newInstance, so we use
//				// newClass.getConstructor() instead
//				Constructor<? extends C> constructor = newClass.getConstructor();
//				return constructor.newInstance();

			} catch (ClassNotFoundException e) {
				// There might be multiple JARs in the directory,
				// so keep looking
				continue;
			} catch (MalformedURLException e) {
				e.printStackTrace();
			}
		}
		throw new ClassNotFoundException(
				"Class " + classpath + " wasn't found in directory " + System.getProperty("user.dir") + directory);
	}
	
	public static void main1(String[] args) {
		Test t = new Test();
		try {
			for (int i =0 ; i < 10; i++) {
				Class c = t.LoadClass("/applicationJars/", "com.tek.esb.dto.req.Payload", Object.class);
				Field[] f = c.getDeclaredFields();
				for (Field f1 : f) {
					System.out.println("Field :: " + f1.getName());
				}
				Thread.sleep(10000);
				System.out.println("**********");
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
