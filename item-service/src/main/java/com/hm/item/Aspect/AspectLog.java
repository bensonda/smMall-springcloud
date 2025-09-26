package com.hm.item.Aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

@Component
@Aspect
public class AspectLog {

    @Pointcut("@annotation(com.hm.item.Annotation.Log)")
    public void pointCut(){

    }
    @Around("pointCut()")
    private Object around(ProceedingJoinPoint pjp) throws Throwable {
        Signature signature = pjp.getSignature();
        MethodSignature signature1 = (MethodSignature) signature;
        String name = signature1.getMethod().getName();

        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        ServletRequestAttributes requestAttributes1 = (ServletRequestAttributes) requestAttributes;
        assert requestAttributes1 != null;
        HttpServletRequest request = requestAttributes1.getRequest();
        String requestURI = request.getRequestURI();
        String method = request.getMethod();
        String localAddr = request.getLocalAddr();

        System.out.println(name+"\n"+requestURI +"\n"+method+"\n"+localAddr);
        return pjp.proceed();
    }
    @Before("pointCut()")
    public void before(JoinPoint joinPoint){

    }
}
