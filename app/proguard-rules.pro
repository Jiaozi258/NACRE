# Android runs Rhino in interpreted mode. Desktop-only optimizer and BeanInfo APIs are unused.
-dontwarn jdk.dynalink.**
-dontwarn java.beans.BeanDescriptor
-dontwarn java.beans.BeanInfo
-dontwarn java.beans.IntrospectionException
-dontwarn java.beans.Introspector
-dontwarn java.beans.PropertyDescriptor
# Rhino resolves built-ins, class names and Java callbacks dynamically.
-keep class org.mozilla.javascript.** { *; }
-keep class * extends org.mozilla.javascript.BaseFunction { *; }
