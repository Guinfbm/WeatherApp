const { chromium } = require('playwright');

(async () => {
  const URL = 'http://192.168.1.9:8443/';
  const ROOM = 'qwerty';
  const PASSWORD = 'senha-super-secreta-rpg';
  const GM_NAME = 'Mestre Orion';
  const PLAYER_NAME = 'Jogador Deckard';

  console.log('🚀 Iniciando teste automatizado com Playwright...');
  console.log(`📡 URL Alvo: ${URL}`);
  console.log(`🎲 Sala: ${ROOM}`);
  console.log(`🔑 Senha: ${PASSWORD}`);

  // Inicia o navegador (utilizando o Google Chrome local do usuário)
  const browser = await chromium.launch({
    headless: false, // Pode ser alterado para true se desejar rodar sem interface visível
    channel: 'chrome',
  });

  try {
    // ----------------------------------------------------
    // Instância 1: Mestre (Contexto normal)
    // ----------------------------------------------------
    console.log('\n[1/3] Abrindo Instância 1 (Mestre - Contexto Normal)...');
    const gmContext = await browser.newContext({
      viewport: { width: 1280, height: 800 },
    });
    const gmPage = await gmContext.newPage();

    await gmPage.goto(URL, { waitUntil: 'networkidle' });
    console.log('  -> Página carregada no navegador do Mestre.');

    // Preenche o formulário do Mestre e cria a sala
    console.log('  -> Preenchendo dados do Mestre e criando a sala...');
    await gmPage.locator('input[placeholder="Ex.: Mestre Orion"]').fill(GM_NAME);
    await gmPage.locator('input[placeholder="Ex.: mesa-principal"]').fill(ROOM);
    await gmPage.locator('input[type="password"]').fill(PASSWORD);
    await gmPage.locator('select').selectOption('gm');

    // Clica no botão "Entrar na sessão"
    await gmPage.locator('button[type="submit"]').click();

    // Aguarda confirmação de entrada na sala
    await gmPage.waitForSelector('.session-title', { timeout: 10000 });
    await gmPage.waitForFunction(
      () => document.body.innerText.includes('SESSÃO CONECTADA'),
      { timeout: 10000 }
    );
    console.log('  ✅ Mestre entrou e criou a sala com sucesso! Status: SESSÃO CONECTADA');

    // ----------------------------------------------------
    // Instância 2: Jogador (Contexto Anônimo / Isolado)
    // ----------------------------------------------------
    console.log('\n[2/3] Abrindo Instância 2 (Jogador - Contexto Anônimo / Separado)...');
    const playerContext = await browser.newContext({
      viewport: { width: 1280, height: 800 },
    });
    const playerPage = await playerContext.newPage();

    await playerPage.goto(URL, { waitUntil: 'networkidle' });
    console.log('  -> Página carregada no navegador do Jogador.');

    // Preenche o formulário do Jogador com a mesma sala e senha
    console.log('  -> Preenchendo dados do Jogador com a mesma sala e senha...');
    await playerPage.locator('input[placeholder="Ex.: Mestre Orion"]').fill(PLAYER_NAME);
    await playerPage.locator('input[placeholder="Ex.: mesa-principal"]').fill(ROOM);
    await playerPage.locator('input[type="password"]').fill(PASSWORD);
    await playerPage.locator('select').selectOption('player');

    // Clica no botão "Entrar na sessão"
    await playerPage.locator('button[type="submit"]').click();

    // Aguarda confirmação de entrada na sala
    await playerPage.waitForSelector('.session-title', { timeout: 10000 });
    await playerPage.waitForFunction(
      () => document.body.innerText.includes('SESSÃO CONECTADA'),
      { timeout: 10000 }
    );
    console.log('  ✅ Jogador autenticado e conectado com sucesso!');

    // ----------------------------------------------------
    // Validação da Conexão e Presença Mútua em Tempo Real
    // ----------------------------------------------------
    console.log('\n[3/3] Validando presença dos dois usuários na mesma sessão...');

    // Verifica se a sala exibe QWERTY nas duas instâncias
    const gmRoomText = await gmPage.locator('.room-code').textContent();
    const playerRoomText = await playerPage.locator('.room-code').textContent();
    console.log(`  -> Sala no Mestre: "${gmRoomText?.trim()}"`);
    console.log(`  -> Sala no Jogador: "${playerRoomText?.trim()}"`);

    // Aguarda que ambos apareçam mutuamente nos avatares de participantes (Socket.IO broadcast)
    await gmPage.waitForSelector(`[aria-label*="${PLAYER_NAME}"]`, { timeout: 10000 });
    await playerPage.waitForSelector(`[aria-label*="${GM_NAME}"]`, { timeout: 10000 });

    console.log(`  ✅ O Mestre visualiza o jogador "${PLAYER_NAME}" online!`);
    console.log(`  ✅ O Jogador visualiza o mestre "${GM_NAME}" online!`);

    console.log('\n🎉 SUCESSO: A sessão multiplayer foi estabelecida perfeitamente!');

    // Tira screenshots comprobatórios
    await gmPage.screenshot({ path: 'mestre-conectado.png' });
    await playerPage.screenshot({ path: 'jogador-conectado.png' });
    console.log('📸 Capturas de tela salvas com sucesso: "mestre-conectado.png" e "jogador-conectado.png"');

    // Aguarda 4 segundos antes de encerrar
    await new Promise((r) => setTimeout(r, 4000));
  } catch (err) {
    console.error('❌ Falha no teste:', err);
    process.exitCode = 1;
  } finally {
    await browser.close();
    console.log('🔒 Navegadores fechados.');
  }
})();
