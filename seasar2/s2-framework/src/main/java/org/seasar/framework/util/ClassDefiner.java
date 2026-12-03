/*
 * Copyright 2004-2015 the Seasar Foundation and the Others.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language
 * governing permissions and limitations under the License.
 */
package org.seasar.framework.util;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Defines a class with the supported {@link MethodHandles.Lookup#defineClass}
 * API on Java 9 and later.
 * <p>
 * This avoids reflective access to the protected
 * {@link ClassLoader#defineClass(String, byte[], int, int)} method and the
 * {@code --add-opens java.base/java.lang=ALL-UNNAMED} option. The lookup is
 * obtained from an anchor class that must be in the same package and loaded
 * by the same class loader as the class being defined. Java 8 has no
 * {@code Lookup#defineClass} method, so this class reports itself unavailable
 * and callers keep the legacy reflective path.
 * </p>
 */
public abstract class ClassDefiner {

    private static final Method PRIVATE_LOOKUP_IN_METHOD = getPrivateLookupInMethod();

    private static final Method LOOKUP_DEFINE_CLASS_METHOD = getLookupDefineClassMethod();

    /**
     * Creates a new instance.
     */
    protected ClassDefiner() {
    }

    /**
     * Returns whether the {@link MethodHandles.Lookup#defineClass} API is
     * available on the running Java virtual machine.
     * 
     * @return <code>true</code> if the lookup based definition is available
     */
    public static boolean isAvailable() {
        return PRIVATE_LOOKUP_IN_METHOD != null
                && LOOKUP_DEFINE_CLASS_METHOD != null;
    }

    /**
     * Defines a class with {@link MethodHandles.Lookup#defineClass} if the
     * running Java virtual machine supports it and the anchor class can be
     * used for the definition.
     * 
     * @param anchorClass
     *            a class in the same package and class loader as the class to
     *            define
     * @param classLoader
     *            the class loader that defines the class
     * @param className
     *            the name of the class to define
     * @param bytes
     *            the class file bytes
     * @param offset
     *            the start offset of the class file in <code>bytes</code>
     * @param length
     *            the length of the class file in <code>bytes</code>
     * @return the defined class, or <code>null</code> if the lookup based
     *         definition is not available for the arguments
     * @throws LinkageError
     *             if the class cannot be defined, for example because it is
     *             already loaded
     */
    public static Class defineClass(final Class anchorClass,
            final ClassLoader classLoader, final String className,
            final byte[] bytes, final int offset, final int length) {
        if (anchorClass == null || !isAvailable()
                || anchorClass.getClassLoader() != classLoader
                || !isSamePackage(anchorClass.getName(), className)) {
            return null;
        }
        try {
            final Object lookup = MethodHandles.lookup();
            final Object privateLookup = PRIVATE_LOOKUP_IN_METHOD.invoke(null,
                    new Object[] { anchorClass, lookup });
            final byte[] classBytes = copyIfNeeded(bytes, offset, length);
            return (Class) LOOKUP_DEFINE_CLASS_METHOD.invoke(privateLookup,
                    new Object[] { classBytes });
        } catch (final InvocationTargetException e) {
            final Throwable cause = e.getTargetException();
            if (cause instanceof LinkageError) {
                throw (LinkageError) cause;
            }
            return null;
        } catch (final Exception e) {
            return null;
        }
    }

    private static boolean isSamePackage(final String anchorClassName,
            final String className) {
        return getPackageName(anchorClassName).equals(
                getPackageName(className));
    }

    private static String getPackageName(final String className) {
        final int index = className.lastIndexOf('.');
        if (index < 0) {
            return "";
        }
        return className.substring(0, index);
    }

    private static byte[] copyIfNeeded(final byte[] bytes, final int offset,
            final int length) {
        if (offset == 0 && length == bytes.length) {
            return bytes;
        }
        final byte[] copy = new byte[length];
        System.arraycopy(bytes, offset, copy, 0, length);
        return copy;
    }

    private static Method getPrivateLookupInMethod() {
        try {
            return MethodHandles.class.getMethod("privateLookupIn",
                    new Class[] { Class.class, MethodHandles.Lookup.class });
        } catch (final NoSuchMethodException e) {
            return null;
        } catch (final RuntimeException e) {
            return null;
        }
    }

    private static Method getLookupDefineClassMethod() {
        try {
            return MethodHandles.Lookup.class.getMethod("defineClass",
                    new Class[] { byte[].class });
        } catch (final NoSuchMethodException e) {
            return null;
        } catch (final RuntimeException e) {
            return null;
        }
    }
}
