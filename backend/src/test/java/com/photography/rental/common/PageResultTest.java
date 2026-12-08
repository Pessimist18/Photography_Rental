package com.photography.rental.common;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageResultTest {

    @Test
    void convertsMybatisPageToApiPage() throws Exception {
        Class<?> pageClass = Class.forName("com.baomidou.mybatisplus.extension.plugins.pagination.Page");
        Object page = pageClass.getConstructor().newInstance();
        invoke(page, "setRecords", new Class<?>[]{List.class}, List.of("item-11", "item-12"));
        invoke(page, "setTotal", new Class<?>[]{long.class}, 22L);
        invoke(page, "setCurrent", new Class<?>[]{long.class}, 2L);
        invoke(page, "setSize", new Class<?>[]{long.class}, 10L);

        Class<?> resultClass = Class.forName("com.photography.rental.common.PageResult");
        Method from = resultClass.getMethod("from", Class.forName("com.baomidou.mybatisplus.core.metadata.IPage"));
        Object result = from.invoke(null, page);

        assertEquals(List.of("item-11", "item-12"), invoke(result, "getRecords"));
        assertEquals(22L, invoke(result, "getTotal"));
        assertEquals(2L, invoke(result, "getPage"));
        assertEquals(10L, invoke(result, "getSize"));
    }

    private static void invoke(Object target, String methodName, Class<?>[] parameterTypes, Object argument) throws Exception {
        target.getClass().getMethod(methodName, parameterTypes).invoke(target, argument);
    }

    private static Object invoke(Object target, String methodName) throws Exception {
        return target.getClass().getMethod(methodName).invoke(target);
    }
}
