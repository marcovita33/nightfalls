@ Punto d'ingresso di un EXE Symbian EKA2. Il caricatore passa in r4 il motivo della chiamata
@ e lascia in cima allo stack i dati del thread (SThreadCreateInfo).
	.syntax unified
	.arm
	.section .text.avvio,"ax",%progbits
	.global _E32Startup
	.type _E32Startup,%function
_E32Startup:
	.word 0xe31f0000	@ tst pc, #0: dice al caricatore che e' un punto d'ingresso EKA2
	cmp r4, #1
	b 1f
	.word 0			@ il caricatore ci scrive l'identificatore del codice: deve stare al byte 12
1:	movls r0, r4
	movls r1, sp
	bls Avvia
	@ Eccezione del processore: come in eexe.lib si passa il blocco a User::HandleException,
	@ ma qui nessuno la gestisce e quella chiamata chiude il programma.
	mov r0, sp
	bic sp, sp, #4
	bl _ZN4User15HandleExceptionEPv
	bl _ZN4User9InvariantEv

@ Funzioni che il compilatore puo' chiamare da solo.
	.global memcpy
	.type memcpy,%function
	.global __aeabi_memcpy
	.type __aeabi_memcpy,%function
	.global __aeabi_memcpy4
	.type __aeabi_memcpy4,%function
	.global __aeabi_memcpy8
	.type __aeabi_memcpy8,%function
memcpy:
__aeabi_memcpy:
__aeabi_memcpy4:
__aeabi_memcpy8:
	mov r3, r0
2:	subs r2, r2, #1
	ldrbpl r12, [r1], #1
	strbpl r12, [r3], #1
	bpl 2b
	bx lr
	.global __aeabi_memclr
	.type __aeabi_memclr,%function
	.global __aeabi_memclr4
	.type __aeabi_memclr4,%function
	.global __aeabi_memclr8
	.type __aeabi_memclr8,%function
__aeabi_memclr:
__aeabi_memclr4:
__aeabi_memclr8:
	mov r2, #0
3:	subs r1, r1, #1
	strbpl r2, [r0], #1
	bpl 3b
	bx lr

@ Dove stanno le tabelle delle eccezioni C++: il sistema le vuole anche se, come qui, sono vuote.
	.section .constdata,"a",%progbits
	.p2align 2
	.global Symbian$$CPP$$Exception$$Descriptor
	.type Symbian$$CPP$$Exception$$Descriptor,%object
Symbian$$CPP$$Exception$$Descriptor:
	.word .ARM.exidx$$Base
	.word .ARM.exidx$$Limit
	.word Image$$ER_RO$$Base
	.word Image$$ER_RO$$Limit
	.size Symbian$$CPP$$Exception$$Descriptor, 16
