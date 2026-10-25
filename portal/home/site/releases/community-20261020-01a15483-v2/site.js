(() => {
  const toggle = document.querySelector('.menu-toggle');
  const navigation = document.getElementById('site-navigation');
  const closeMenu = (restoreFocus = false) => {
    toggle.setAttribute('aria-expanded', 'false');
    toggle.setAttribute('aria-label', '打开导航菜单');
    navigation.classList.remove('is-open');
    if (restoreFocus) toggle.focus();
  };
  toggle.addEventListener('click', () => {
    const expanded = toggle.getAttribute('aria-expanded') !== 'true';
    toggle.setAttribute('aria-expanded', String(expanded));
    toggle.setAttribute('aria-label', expanded ? '关闭导航菜单' : '打开导航菜单');
    navigation.classList.toggle('is-open', expanded);
  });
  navigation.querySelectorAll('a').forEach((link) => link.addEventListener('click', () => closeMenu()));
  document.addEventListener('click', (event) => {
    if (!event.target.closest('.header-inner') && toggle.getAttribute('aria-expanded') === 'true') closeMenu();
  });
  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && toggle.getAttribute('aria-expanded') === 'true') closeMenu(true);
  });
  window.matchMedia('(max-width: 600px)').addEventListener('change', () => closeMenu());

  const concepts = {
    content: {
      title: '把一个念头，变成一段内容。',
      description: '从文字、画面到视频，试着完整表达一个想法。作品不必从“大项目”开始，也可以先是一段脚本或一次短片练习。',
      examples: ['为一个主题写一份短视频脚本', '围绕自己的兴趣做一段视觉故事', '用 AI 创作工具探索不同的内容表达'],
      destination: 'https://park-studio.aiupopc.cn',
      action: '打开 AIGC 创作平台'
    },
    commerce: {
      title: '让一个好产品，被更好地理解。',
      description: '把内容能力放进商品与营销场景，练习怎样把特点讲清楚、把信息组织好。以下只是练习方向，不代表有对应订单在售。',
      examples: ['为一个假设商品整理卖点与介绍', '尝试不同风格的营销文案', '围绕一个产品想法策划内容素材'],
      destination: 'https://park.aiupopc.cn/market',
      action: '看看实际产业需求'
    },
    tools: {
      title: '从一个小问题，做一个小工具。',
      description: '先观察自己的日常：什么事情重复、耗时，或总是做得不顺手？再看看模型和智能体，能不能成为你的帮手。',
      examples: ['尝试让 AI 辅助整理一组公开资料', '探索适合自己习惯的写作辅助方式', '用现成智能体完成一次任务练习'],
      destination: 'https://park.aiupopc.cn/agents',
      action: '探索智能体广场'
    }
  };
  const dialog = document.getElementById('concept-dialog');
  let lastConceptButton = null;
  document.querySelectorAll('[data-concept]').forEach((button) => {
    button.addEventListener('click', () => {
      const concept = concepts[button.dataset.concept];
      if (!concept) return;
      lastConceptButton = button;
      dialog.querySelector('h2').textContent = concept.title;
      dialog.querySelector('.dialog-description').textContent = concept.description;
      const list = dialog.querySelector('.dialog-examples');
      list.replaceChildren(...concept.examples.map((example) => {
        const item = document.createElement('li');
        item.textContent = example;
        return item;
      }));
      const destination = dialog.querySelector('.dialog-destination');
      destination.href = concept.destination;
      destination.firstChild.textContent = concept.action;
      dialog.showModal();
    });
  });
  dialog.querySelector('.dialog-close').addEventListener('click', () => dialog.close());
  dialog.addEventListener('click', (event) => {
    const bounds = dialog.getBoundingClientRect();
    if (event.target === dialog && (event.clientX < bounds.left || event.clientX > bounds.right || event.clientY < bounds.top || event.clientY > bounds.bottom)) dialog.close();
  });
  dialog.addEventListener('close', () => lastConceptButton?.focus());
})();
