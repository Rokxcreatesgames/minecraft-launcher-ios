#import <Foundation/Foundation.h>
#import "JavaRuntimeBridge.h"
#include "jni.h"
#include <stdlib.h>
#include <string.h>

extern void loadfunctions(void);

static JavaVM *sJavaVM = NULL;

@implementation JavaRuntimeBridge

+ (NSString *)runHelloWorld {
    @synchronized(self) {
        JNIEnv *env = NULL;

        if (sJavaVM == NULL) {
            NSString *resourcePath =
                [[NSBundle mainBundle] resourcePath];

            NSString *jarPath =
                [resourcePath stringByAppendingPathComponent:@"HelloWorld.jar"];

            if (![[NSFileManager defaultManager] fileExistsAtPath:jarPath]) {
                return @"ERROR: HelloWorld.jar is missing from app resources.";
            }

            NSString *classpath =
                [NSString stringWithFormat:@"-Djava.class.path=%@", jarPath];

            JavaVMOption options[1];
            options[0].optionString = strdup([classpath UTF8String]);

            JavaVMInitArgs args;
            memset(&args, 0, sizeof(args));

            args.version = JNI_VERSION_1_8;
            args.nOptions = 1;
            args.options = options;
            args.ignoreUnrecognized = JNI_FALSE;

            loadfunctions();

            jint result = JNI_CreateJavaVM(
                &sJavaVM,
                (void **)&env,
                &args
            );

            free(options[0].optionString);

            if (result != JNI_OK) {
                sJavaVM = NULL;
                return [NSString stringWithFormat:
                    @"ERROR: JNI_CreateJavaVM failed (%d).", result];
            }
        } else {
            jint status = (*sJavaVM)->GetEnv(
                sJavaVM,
                (void **)&env,
                JNI_VERSION_1_8
            );

            if (status == JNI_EDETACHED) {
                status = (*sJavaVM)->AttachCurrentThread(
                    sJavaVM,
                    (void **)&env,
                    NULL
                );
            }

            if (status != JNI_OK) {
                return @"ERROR: Could not attach to the Java VM.";
            }
        }

        jclass javaClass = (*env)->FindClass(env, "HelloWorld");

        if (javaClass == NULL) {
            if ((*env)->ExceptionCheck(env)) {
                (*env)->ExceptionDescribe(env);
                (*env)->ExceptionClear(env);
            }
            return @"ERROR: Could not find HelloWorld class.";
        }

        jmethodID method = (*env)->GetStaticMethodID(
            env,
            javaClass,
            "message",
            "()Ljava/lang/String;"
        );

        if (method == NULL) {
            if ((*env)->ExceptionCheck(env)) {
                (*env)->ExceptionDescribe(env);
                (*env)->ExceptionClear(env);
            }
            return @"ERROR: Could not find Java message() method.";
        }

        jstring javaResult = (jstring)(*env)->CallStaticObjectMethod(
            env,
            javaClass,
            method
        );

        if ((*env)->ExceptionCheck(env)) {
            (*env)->ExceptionDescribe(env);
            (*env)->ExceptionClear(env);
            return @"ERROR: Java program threw an exception.";
        }

        if (javaResult == NULL) {
            return @"ERROR: Java returned an empty result.";
        }

        const char *utf8 = (*env)->GetStringUTFChars(
            env,
            javaResult,
            NULL
        );

        if (utf8 == NULL) {
            return @"ERROR: Could not read Java result.";
        }

        NSString *result = [NSString stringWithUTF8String:utf8];

        (*env)->ReleaseStringUTFChars(env, javaResult, utf8);

        return result ?: @"ERROR: Invalid Java result.";
    }
}

@end