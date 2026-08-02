app.controller("dashboard-ctrl", function ($scope, $http) {
  var currentDate = new Date();
  var sixDaysAgo = new Date(currentDate);
  sixDaysAgo.setDate(currentDate.getDate() - 6);

  $http.get("/rest/orders/totalAmountCurrentDay").then(resp => {
    $scope.sale = resp.data;
  })

  $http.get("/rest/accounts/signupCurrentDay").then(resp => {
    $scope.signupCurrentDay = resp.data;
  })

  $http.get("/rest/orders/totalProductSold").then(resp => {
    $scope.totalProductSold = resp.data;
  })

  const top3chart = document.getElementById('top3product');

  $.ajax({
    url: '/rest/orders/top5ProductAWeek',
    type: 'GET',
    success: function (data) {
      const limit_data = data.slice(0, 3);
      const labels = limit_data.map((item) => item[0]);
      const data_labels = limit_data.map((item) => item[1]);
      const data_chart = {
        labels: labels,
        datasets: [{
          label: 'Số Lượng',
          data: data_labels,
          backgroundColor: [
            '#00d284',
            '#3b82f6',
            '#f59e0b'
          ],
          borderWidth: 0,
          hoverOffset: 8
        }]
      };
      const config = {
        type: 'doughnut',
        data: data_chart,
        options: {
          cutout: '75%',
          plugins: {
            legend: {
              position: 'bottom',
              labels: {
                usePointStyle: true,
                padding: 20,
                font: { family: "'Outfit', sans-serif", size: 12, weight: '500' }
              }
            },
            tooltip: {
              backgroundColor: 'rgba(15, 23, 42, 0.9)',
              titleFont: { size: 13, family: "'Outfit', sans-serif" },
              bodyFont: { size: 14, family: "'Outfit', sans-serif", weight: 'bold' },
              padding: 12,
              cornerRadius: 12
            }
          }
        }
      };

      new Chart(top3chart, config);
    },
    error: function (xhr, status, error) {
      console.error(xhr.responseText);
    }
  });

  const revenueAWeekChart = document.getElementById('revenue');

  $scope.loadAvenue = function (startDay, endDay) {
    $.ajax({
      url: '/rest/orders/revenueAWeek',
      type: 'GET',
      data: {
        start: startDay,
        end: endDay
      },
      success: function (data) {
        const labels = data.map((item) => item[0]);
        const data_labels = data.map((item) => item[1]);
        const ctx = revenueAWeekChart.getContext('2d');
        const gradient = ctx.createLinearGradient(0, 0, 0, 350);
        gradient.addColorStop(0, 'rgba(0, 210, 132, 0.4)');
        gradient.addColorStop(1, 'rgba(0, 210, 132, 0.0)');

        const data_chart = {
          labels: labels,
          datasets: [{
            label: 'Doanh Thu',
            data: data_labels,
            fill: true,
            backgroundColor: gradient,
            borderColor: '#00d284',
            borderWidth: 3,
            tension: 0.4,
            pointBackgroundColor: '#ffffff',
            pointBorderColor: '#00d284',
            pointBorderWidth: 2,
            pointRadius: 4,
            pointHoverRadius: 6
          }]
        };
        const config = {
          type: 'line',
          data: data_chart,
          options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
              legend: {
                display: false
              },
              tooltip: {
                backgroundColor: 'rgba(15, 23, 42, 0.9)',
                titleFont: { size: 13, family: "'Outfit', sans-serif" },
                bodyFont: { size: 14, family: "'Outfit', sans-serif", weight: 'bold' },
                padding: 12,
                cornerRadius: 12,
                displayColors: false,
                callbacks: {
                  label: function (context) {
                    let label = context.parsed.y;
                    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(label);
                  }
                }
              }
            },
            scales: {
              x: {
                grid: { display: false, drawBorder: false },
                ticks: { font: { family: "'Outfit', sans-serif", size: 12 }, color: '#64748b' }
              },
              y: {
                beginAtZero: true,
                grid: { color: '#f1f5f9', drawBorder: false, borderDash: [5, 5] },
                ticks: {
                  font: { family: "'Outfit', sans-serif", size: 12 },
                  color: '#94a3b8',
                  callback: function (value) {
                    if (value >= 1000000) return (value / 1000000) + 'M ₫';
                    if (value >= 1000) return (value / 1000) + 'k ₫';
                    return value + ' ₫';
                  }
                }
              }
            }
          }
        };

        if (window.revenueChart) {
          window.revenueChart.destroy();
        }

        window.revenueChart = new Chart(revenueAWeekChart, config);
      },
      error: function (xhr, status, error) {
        console.error(xhr.responseText);
      }
    });
  }

  $scope.loadAvenue(formatDate(sixDaysAgo), formatDate(currentDate));

  $scope.startDate = sixDaysAgo;
  $scope.endDate = currentDate;

  $scope.filterAvenue = function () {
    $scope.loadAvenue(formatDate($scope.startDate), formatDate($scope.endDate));
  }

  function formatDate(date) {
    var year = date.getFullYear();
    var month = ('0' + (date.getMonth() + 1)).slice(-2);
    var day = ('0' + date.getDate()).slice(-2);
    return year + '-' + month + '-' + day;
  }
}); 
