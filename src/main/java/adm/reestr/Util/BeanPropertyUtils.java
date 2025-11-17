package adm.reestr.Util;

import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;

import java.beans.PropertyDescriptor;
import java.util.HashSet;
import java.util.Set;

public class BeanPropertyUtils {

    /**
     * Возвращает массив имен свойств, которые равны null.
     *
     * @param source объект для проверки
     * @return массив имен свойств со значением null
     */
    public static String[] getNullPropertyNames(Object source) {
        final BeanWrapper src = new BeanWrapperImpl(source);
        PropertyDescriptor[] pds = src.getPropertyDescriptors();
        Set<String> nullProps = new HashSet<>();

        for (PropertyDescriptor pd : pds) {
            String propertyName = pd.getName();
            System.out.println(propertyName);
            System.out.println(src.getPropertyValue(propertyName));
            if (src.getPropertyValue(propertyName) == null) {
                nullProps.add(propertyName);
            }
        }
        nullProps.add("student");
        nullProps.add("studentDocument");
        System.out.println(nullProps);
        return nullProps.toArray(new String[0]);
    }
}
