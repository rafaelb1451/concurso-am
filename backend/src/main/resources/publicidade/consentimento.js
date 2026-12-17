/*
 * Consentimento de publicidade (páginas públicas de conteúdo).
 *
 * Nada do Google é carregado antes do "Aceitar". Sem escolha, com "Rejeitar" ou com o navegador
 * pedindo privacidade (GPC / Não rastrear), a página fica sem anúncio e sem cookie de terceiro.
 *
 * Servido embutido na página com nonce (ver Anuncios.java); a CSP "strict-dynamic" só deixa carregar
 * o que este script criar. CMP certificada: trocar este arquivo pelo carregador dela.
 */
(function () {
  'use strict'
  var CHAVE = 'qb_consentimento'
  var VERSAO = 2 // mudou a finalidade, os termos ou entrou fornecedor novo: somar 1 pergunta de novo a todos
  var VALIDADE_MS = 180 * 24 * 60 * 60 * 1000
  var atual = document.currentScript
  var cliente = atual ? atual.getAttribute('data-cliente') : ''
  var raiz = document.documentElement
  var carregado = false

  function ler() {
    try {
      var c = JSON.parse(localStorage.getItem(CHAVE))
      if (c && c.versao === VERSAO && Date.now() - c.em < VALIDADE_MS) return c.anuncios === true
    } catch (e) { /* armazenamento bloqueado ou inválido: pergunta de novo */ }
    return null
  }

  function gravar(aceitou) {
    try {
      localStorage.setItem(CHAVE, JSON.stringify({ versao: VERSAO, anuncios: aceitou, em: Date.now() }))
    } catch (e) { /* sem armazenamento, a escolha vale só para esta página */ }
  }

  function pedePrivacidade() {
    return navigator.globalPrivacyControl === true || navigator.doNotTrack === '1'
  }

  function carregar() {
    if (carregado || !cliente) return
    carregado = true
    raiz.classList.add('com-anuncios')
    var s = document.createElement('script')
    s.async = true
    s.crossOrigin = 'anonymous'
    s.src = 'https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=' + encodeURIComponent(cliente)
    document.head.appendChild(s)
    var fila = (window.adsbygoogle = window.adsbygoogle || [])
    document.querySelectorAll('ins.adsbygoogle').forEach(function (bloco) {
      // bloco escondido nesta largura de tela (lateral no celular) não pede anúncio
      if (bloco.offsetWidth > 0) fila.push({})
    })
  }

  var escolha = ler()
  if (escolha === true) raiz.classList.add('com-anuncios') // reserva o espaço antes de desenhar (CLS)

  function iniciar() {
    var aviso = document.getElementById('consentimento')
    if (!aviso) return

    function decidir(aceitou) {
      var tinhaAnuncio = carregado
      gravar(aceitou)
      aviso.hidden = true
      if (aceitou) carregar()
      else if (tinhaAnuncio) location.reload() // só recarregando o script do Google sai da página
    }

    aviso.querySelector('[data-consentimento="aceitar"]').addEventListener('click', function () { decidir(true) })
    aviso.querySelector('[data-consentimento="rejeitar"]').addEventListener('click', function () { decidir(false) })
    document.querySelectorAll('[data-consentimento="abrir"]').forEach(function (b) {
      b.addEventListener('click', function () {
        aviso.hidden = false
        aviso.focus()
      })
    })

    if (escolha === true) carregar()
    else if (escolha === null && !pedePrivacidade()) aviso.hidden = false
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar)
  else iniciar()
})()
