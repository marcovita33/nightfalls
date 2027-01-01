#pragma once
#include <stdint.h>
int32_t nf_largo(void); int32_t nf_alto(void); void nf_mostra(void*,int32_t,int32_t); int32_t nf_evento(void*); void nf_diario(void*);
int32_t nf_apri(void*,int32_t); void nf_chiudi(int32_t); int32_t nf_leggi(int32_t,void*,int32_t); int32_t nf_scrivi(int32_t,void*,int32_t); void nf_salta(int32_t,int32_t);
int32_t nf_misura(void*); int32_t nf_cartella(void*); int32_t nf_crea(void*); int32_t nf_elimina(void*); int32_t nf_rinomina(void*,void*); int32_t nf_elenca(void*,void*,int32_t);
int32_t nf_immagine(void*,int32_t,void*); void nf_copia(void*); void nf_nota(int32_t,int32_t); int32_t nf_gps(void*,int32_t); void nf_luce(int32_t); int32_t nf_batteria(void); void nf_spegni(int32_t);
