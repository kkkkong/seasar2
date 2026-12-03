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

import javassist.ClassPool;
import javassist.CtClass;
import junit.framework.TestCase;

/**
 * Tests for {@link ClassDefiner}.
 * 
 * @author OpenBot
 */
public class ClassDefinerTest extends TestCase {

    private static int counter;

    /**
     * Tests that a class in the same package as the anchor class is defined.
     * 
     * @throws Exception
     *             if the class file cannot be generated
     */
    public void testDefineClassInSamePackage() throws Exception {
        if (!ClassDefiner.isAvailable()) {
            return;
        }
        final String className = newClassName();
        final byte[] bytes = createClassBytes(className);
        final Class clazz = ClassDefiner.defineClass(getClass(), getClass()
                .getClassLoader(), className, bytes, 0, bytes.length);
        assertNotNull(clazz);
        assertEquals(className, clazz.getName());
        assertSame(getClass().getClassLoader(), clazz.getClassLoader());
    }

    /**
     * Tests that the offset and length arguments select the class file bytes.
     * 
     * @throws Exception
     *             if the class file cannot be generated
     */
    public void testDefineClassWithOffset() throws Exception {
        if (!ClassDefiner.isAvailable()) {
            return;
        }
        final String className = newClassName();
        final byte[] classBytes = createClassBytes(className);
        final byte[] bytes = new byte[classBytes.length + 10];
        System.arraycopy(classBytes, 0, bytes, 5, classBytes.length);
        final Class clazz = ClassDefiner.defineClass(getClass(), getClass()
                .getClassLoader(), className, bytes, 5, classBytes.length);
        assertNotNull(clazz);
        assertEquals(className, clazz.getName());
    }

    /**
     * Tests that a class in another package is not defined with the anchor
     * class.
     * 
     * @throws Exception
     *             if the class file cannot be generated
     */
    public void testDefineClassInOtherPackage() throws Exception {
        final String className = "org.seasar.framework.util.other.Generated"
                + counter++;
        final byte[] bytes = createClassBytes(className);
        assertNull(ClassDefiner.defineClass(getClass(), getClass()
                .getClassLoader(), className, bytes, 0, bytes.length));
    }

    /**
     * Tests that a class for another class loader is not defined with the
     * anchor class.
     * 
     * @throws Exception
     *             if the class file cannot be generated
     */
    public void testDefineClassWithOtherClassLoader() throws Exception {
        final String className = newClassName();
        final byte[] bytes = createClassBytes(className);
        final ClassLoader otherClassLoader = new ClassLoader() {
        };
        assertNull(ClassDefiner.defineClass(getClass(), otherClassLoader,
                className, bytes, 0, bytes.length));
    }

    /**
     * Tests that a null anchor class does not define a class.
     * 
     * @throws Exception
     *             if the class file cannot be generated
     */
    public void testDefineClassWithNullAnchorClass() throws Exception {
        final String className = newClassName();
        final byte[] bytes = createClassBytes(className);
        assertNull(ClassDefiner.defineClass(null, getClass()
                .getClassLoader(), className, bytes, 0, bytes.length));
    }

    private static String newClassName() {
        return ClassDefinerTest.class.getName() + "$Generated" + counter++;
    }

    private static byte[] createClassBytes(final String className)
            throws Exception {
        final ClassPool classPool = new ClassPool(true);
        final CtClass ctClass = classPool.makeClass(className);
        return ctClass.toBytecode();
    }
}
