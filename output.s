.section .data
.fmt_int:  .string "%ld\n"
.fmt_str:  .string "%s\n"
.read_buf: .space 32
.fmt_read: .string "%ld"

.section .text
.global main
main:
  pushq %rbp
  movq  %rsp, %rbp
  subq  $80, %rsp

  # a = 0
  movq $0, %rax
  movq %rax, -8(%rbp)

  # b = 1
  movq $1, %rax
  movq %rax, -16(%rbp)

  # i = 0
  movq $0, %rax
  movq %rax, -24(%rbp)

  # temp = 0
  movq $0, %rax
  movq %rax, -32(%rbp)

  # L0:
L0:

  # t0 = i < 8
  movq -24(%rbp), %rax
  movq %rax, %rcx
  movq $8, %rax
  cmpq %rax, %rcx
  setl %al
  movzbq %al, %rax
  movq %rax, -40(%rbp)

  # ifFalse t0 goto L1
  movq -40(%rbp), %rax
  cmpq $0, %rax
  je L1

  # t1 = a + b
  movq -8(%rbp), %rax
  movq %rax, %rcx
  movq -16(%rbp), %rax
  addq %rcx, %rax
  movq %rax, -56(%rbp)

  # temp = t1
  movq -56(%rbp), %rax
  movq %rax, -32(%rbp)

  # a = b
  movq -16(%rbp), %rax
  movq %rax, -8(%rbp)

  # b = temp
  movq -32(%rbp), %rax
  movq %rax, -16(%rbp)

  # t2 = i + 1
  movq -24(%rbp), %rax
  movq %rax, %rcx
  movq $1, %rax
  addq %rcx, %rax
  movq %rax, -64(%rbp)

  # i = t2
  movq -64(%rbp), %rax
  movq %rax, -24(%rbp)

  # goto L0
  jmp L0

  # L1:
L1:

  # print b
  movq -16(%rbp), %rax
  movq %rax, %rsi
  leaq .fmt_int(%rip), %rdi
  xorq %rax, %rax
  call printf


  movq $0, %rax       # código de saída 0
  movq %rbp, %rsp
  popq %rbp
  ret
