#include "tinyasr.h"
#include <stdio.h>
#include <stdlib.h>
int main(int c,char**v){char e[512];tinyasr_models*m=tinyasr_load_file(v[1],"vad.onnx",e,512);if(!m){puts(e);return 1;}
printf("langs:");for(unsigned i=0;i<tinyasr_lang_count(m);i++)printf(" %s",tinyasr_lang(m,i));puts("");
tinyasr_set_threads(m,4);
tinyasr_file*f=tinyasr_file_new(m,v[2],0,e,512);if(!f){puts(e);return 1;}FILE*p=fopen(v[3],"rb");float b[16000];size_t n;const char*s;
while((n=fread(b,4,16000,p))>0){tinyasr_file_push(f,b,n);while((s=tinyasr_file_next(f)))puts(s);}
tinyasr_file_finish(f);while((s=tinyasr_file_next(f)))puts(s);tinyasr_file_free(f);tinyasr_free(m);}
